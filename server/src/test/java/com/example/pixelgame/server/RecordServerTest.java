package com.example.pixelgame.server;

import static com.example.pixelgame.online.OnlineContract.*;
import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

/** Real HTTP + real file-backed SQL, including restart persistence and concurrent retries. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RecordServerTest {
    @TempDir static Path directory;
    static ConfigurableApplicationContext context;
    static RecordService service;
    static JdbcTemplate db;
    static String base;
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static PlayerCredentials persisted;

    @BeforeAll static void start() {
        context = new SpringApplicationBuilder(RecordServer.class).run("--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:"+directory.resolve("records").toString().replace('\\','/')+";MODE=MySQL;DATABASE_TO_LOWER=TRUE",
                "--spring.main.banner-mode=off", "--logging.level.root=WARN");
        service=context.getBean(RecordService.class); db=context.getBean(JdbcTemplate.class);
        base="http://127.0.0.1:"+context.getEnvironment().getProperty("local.server.port");
    }
    @AfterAll static void stop() { if(context!=null) context.close(); }
    static RunSubmission run(int version,int stage,long millis,int damage,int potions,int retries,boolean publish) {
        return new RunSubmission(UUID.randomUUID().toString(),"LGH",version,stage,4,true,millis,damage,potions,retries,false,publish);
    }
    static String json(RunSubmission r) {
        return """
            {"runId":"%s","initials":"%s","rulesVersion":%d,"startStage":%d,"reachedStage":%d,
             "cleared":%s,"durationMillis":%d,"damageTaken":%d,"potionsUsed":%d,"retries":%d,"assisted":%s,"publish":%s}
            """.formatted(r.runId(),r.initials(),r.rulesVersion(),r.startStage(),r.reachedStage(),r.cleared(),r.durationMillis(),r.damageTaken(),r.potionsUsed(),r.retries(),r.assisted(),r.publish());
    }
    static HttpResponse<String> request(String method,String path,PlayerCredentials user,String body) throws Exception {
        HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(base+path)).header("Content-Type","application/json");
        if(user!=null) b.header("Authorization","Bearer "+user.accessToken());
        b.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(body));
        return HTTP.send(b.build(),HttpResponse.BodyHandlers.ofString());
    }

    @Test @Order(8) void lostIdentityCanBeRestoredButExistingIdentityCannotBeOverwritten() throws Exception {
        PlayerCredentials identity=new PlayerCredentials(UUID.randomUUID().toString(),"a".repeat(43));
        String body="{\"playerId\":\""+identity.playerId()+"\",\"accessToken\":\""+identity.accessToken()+"\"}";
        assertEquals(200,request("POST","/api/players/recover",null,body).statusCode());
        assertEquals(identity.playerId(),service.authenticate("Bearer "+identity.accessToken()));
        assertEquals(200,request("POST","/api/players/recover",null,body).statusCode());
        assertEquals(401,request("POST","/api/players/recover",null,body.replace("a".repeat(43),"b".repeat(43))).statusCode());
        assertEquals(identity.playerId(),service.authenticate("Bearer "+identity.accessToken()));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM players WHERE id=?",Integer.class,identity.playerId()));
        assertEquals(400,request("POST","/api/players/recover",null,"{}").statusCode());
    }

    @Test @Order(1) void httpRegistrationAndAuthentication() throws Exception {
        var response=request("POST","/api/players",null,"{}");
        assertEquals(201,response.statusCode());
        assertTrue(response.body().contains("accessToken"));
        assertEquals(401,request("POST","/api/runs",null,json(run(11,1,10000,0,0,0,true))).statusCode());
        var health=request("GET","/api/health",null,null);
        assertEquals(200,health.statusCode());
        assertTrue(health.body().contains("\"service\":\"deadlight-records\""));
        PlayerCredentials user=service.register();
        assertEquals(user.playerId(),service.authenticate("Bearer "+user.accessToken()));
        assertNotEquals(user.accessToken(),db.queryForObject("SELECT token_hash FROM players WHERE id = ?",String.class,user.playerId()));
    }

    @Test @Order(2) void everyPublishedRunRanksEvenForTheSamePlayer() throws Exception {
        PlayerCredentials a=service.register(),b=service.register();
        RunSubmission old=run(101,1,89000,0,0,0,true).publishAs("OLD");
        service.submit(a.playerId(),old);
        service.submit(b.playerId(),run(101,1,88500,0,0,0,true).publishAs("MID"));
        service.submit(a.playerId(),run(101,1,88000,0,0,0,true).publishAs("NEW"));
        service.submit(a.playerId(),run(101,1,90000,0,0,0,true).publishAs("SLO"));
        service.submit(a.playerId(),run(101,1,87000,0,0,0,false));
        assertTrue(service.submit(a.playerId(),old).duplicate());
        Board board=service.leaderboard(a.playerId(),101,1,10);
        assertEquals(4,board.entries().size());
        assertEquals(List.of(88000L,88500L,89000L,90000L),board.entries().stream().map(Entry::durationMillis).toList());
        assertEquals(List.of("NEW","MID","OLD","SLO"),board.entries().stream().map(Entry::initials).toList());
        assertEquals(List.of(1,2,3,4),board.entries().stream().map(Entry::rank).toList());
        assertEquals(a.playerId(),board.entries().get(0).playerId());
        assertEquals(b.playerId(),board.entries().get(1).playerId());
        assertEquals(a.playerId(),board.entries().get(2).playerId());
        assertEquals(88000,board.personalBest().durationMillis());
        assertEquals(1,board.personalBest().rank());
        assertEquals(2,service.leaderboard(b.playerId(),101,1,10).personalBest().rank());
        assertNull(service.leaderboard(null,101,1,10).personalBest());
        var response=request("GET","/api/leaderboard?rulesVersion=101&startStage=1",b,null);
        assertEquals(200,response.statusCode());
        assertTrue(response.body().contains("\"OLD\""));
        assertTrue(response.body().contains("\"NEW\""));
        assertTrue(response.body().contains("\"SLO\""));
    }

    @Test @Order(3) void privateClearAwardsGoalsAndPublishingIsIdempotent() throws Exception {
        persisted=service.register();
        RunSubmission clear=run(102,1,15000,0,0,0,false);
        SubmissionResult first=service.submit(persisted.playerId(),clear);
        assertEquals(5,first.newlyUnlocked().size());
        assertTrue(service.leaderboard(persisted.playerId(),102,1,10).entries().isEmpty());
        var published=request("POST","/api/runs",persisted,json(clear.publishAs("ABC")));
        assertEquals(200,published.statusCode());
        assertTrue(published.body().contains("\"duplicate\":true"));
        assertTrue(published.body().contains("\"newlyUnlocked\":[]"));
        // A late private copy must never undo a public record.
        assertTrue(service.submit(persisted.playerId(),clear).published());
        assertEquals("ABC",service.leaderboard(persisted.playerId(),102,1,10).personalBest().initials());
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM game_runs WHERE id = ?",Integer.class,clear.runId()));
        assertEquals(5,db.queryForObject("SELECT COUNT(*) FROM player_achievements WHERE player_id = ?",Integer.class,persisted.playerId()));
        RunSubmission changed=new RunSubmission(clear.runId(),"ABC",102,1,4,true,14000,0,0,0,false,true);
        assertEquals(409,request("POST","/api/runs",persisted,json(changed)).statusCode());
    }

    @Test @Order(4) void practiceAndRuleVersionsAreSeparateAndGoalsRequireCampaign() {
        PlayerCredentials user=service.register();
        service.submit(user.playerId(),run(103,2,10000,0,0,0,true));
        assertTrue(service.achievements(user.playerId()).stream().noneMatch(Achievement::unlocked));
        assertTrue(service.leaderboard(user.playerId(),103,1,10).entries().isEmpty());
        assertTrue(service.leaderboard(user.playerId(),104,2,10).entries().isEmpty());
        assertEquals(1,service.leaderboard(user.playerId(),103,2,10).entries().size());
        var result=service.submit(user.playerId(),run(103,1,20000,20,1,1,true));
        assertEquals(List.of("FIRST_CLEAR","SPEED_CLEAR"),result.newlyUnlocked());
    }

    @Test @Order(5) void invalidAndAssistedRunsAreRejected() throws Exception {
        PlayerCredentials user=service.register();
        assertEquals(400,request("POST","/api/runs",user,json(run(105,1,-100,0,0,0,true))).statusCode());
        assertEquals(400,request("POST","/api/runs",user,json(run(105,1,12345,0,0,0,true))).statusCode());
        assertEquals(400,request("POST","/api/runs",user,json(run(105,1,10000,0,0,0,true)).replace("\"assisted\":false","\"assisted\":true")).statusCode());
        assertEquals(400,request("POST","/api/runs",user,"{}").statusCode());
        assertEquals(400,request("GET","/api/leaderboard?limit=999",user,null).statusCode());
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM game_runs WHERE player_id = ?",Integer.class,user.playerId()));
    }

    @Test @Order(6) void concurrentRetriesNeverDuplicateRunOrAchievements() throws Exception {
        PlayerCredentials user=service.register(); RunSubmission clear=run(106,1,10000,0,0,0,true);
        var pool=Executors.newFixedThreadPool(4);
        try {
            var tasks=java.util.stream.IntStream.range(0,8).<Callable<SubmissionResult>>mapToObj(i -> () -> service.submit(user.playerId(),clear)).toList();
            for(var future:pool.invokeAll(tasks)) assertTrue(future.get().published());
        } finally { pool.shutdownNow(); }
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM game_runs WHERE id = ?",Integer.class,clear.runId()));
        assertEquals(5,db.queryForObject("SELECT COUNT(*) FROM player_achievements WHERE player_id = ?",Integer.class,user.playerId()));
    }

    @Test @Order(7) void recordsAndPlayerIdentitySurviveServerRestart() {
        context.close(); start();
        assertEquals(persisted.playerId(),service.authenticate("Bearer "+persisted.accessToken()));
        assertEquals(5,service.achievements(persisted.playerId()).stream().filter(Achievement::unlocked).count());
        assertNotNull(service.leaderboard(persisted.playerId(),102,1,10).personalBest());
        assertEquals(List.of(88000L,88500L,89000L,90000L),service.leaderboard(null,101,1,10).entries().stream().map(Entry::durationMillis).toList());
    }

    @Test @Order(9) void personalBestIsAvailableOutsideTheTopTen() {
        PlayerCredentials a=service.register(),b=service.register();
        service.submit(a.playerId(),run(107,1,90000,0,0,0,true));
        service.submit(a.playerId(),run(107,1,89000,0,0,0,true).publishAs("OWN"));
        for(int i=0;i<12;i++)service.submit(b.playerId(),run(107,1,10000+i*1000,0,0,0,true));
        Board board=service.leaderboard(a.playerId(),107,1,10);
        assertEquals(10,board.entries().size());
        assertTrue(board.entries().stream().allMatch(entry->entry.playerId().equals(b.playerId())));
        assertEquals(13,board.personalBest().rank());
        assertEquals(89000,board.personalBest().durationMillis());
        assertEquals("OWN",board.personalBest().initials());
        assertEquals(3,service.leaderboard(a.playerId(),107,1,3).entries().size());
    }

    @Test @Order(10) void equalTimesFromDifferentRunsRemainSeparateAndStable() {
        PlayerCredentials user=service.register();
        service.submit(user.playerId(),run(108,1,88000,0,0,0,true).publishAs("AAA"));
        service.submit(user.playerId(),run(108,1,88000,0,0,0,true).publishAs("BBB"));
        Board board=service.leaderboard(user.playerId(),108,1,10);
        assertEquals(2,board.entries().size());
        assertEquals(java.util.Set.of("AAA","BBB"),new java.util.HashSet<>(board.entries().stream().map(Entry::initials).toList()));
        assertEquals(List.of(1,2),board.entries().stream().map(Entry::rank).toList());
        assertEquals(board.entries().get(0),board.personalBest());
        assertEquals(board,service.leaderboard(user.playerId(),108,1,10));
    }

    @Test @Order(11) void speedClearIncludesExactlyTwoMinutesButNotOneTenthOver() {
        PlayerCredentials user=service.register();
        var slow=service.submit(user.playerId(),run(109,1,120100,1,1,1,false));
        assertEquals(List.of("FIRST_CLEAR"),slow.newlyUnlocked());
        RunSubmission exact=run(109,1,120000,1,1,1,false);
        assertEquals(List.of("SPEED_CLEAR"),service.submit(user.playerId(),exact).newlyUnlocked());
        assertTrue(service.submit(user.playerId(),exact.publishAs("SPD")).newlyUnlocked().isEmpty());
        assertFalse(service.achievements(user.playerId()).stream().filter(a->a.id().equals("THREE_CLEARS")).findFirst().orElseThrow().unlocked());
    }

    @Test @Order(12) void threeClearsCountDistinctCampaignsAcrossVersionsAndPublicationStates() throws Exception {
        PlayerCredentials user=service.register();
        service.submit(user.playerId(),run(110,2,180000,1,1,1,true));
        RunSubmission first=run(110,1,180000,1,1,1,false);
        service.submit(user.playerId(),first);
        service.submit(user.playerId(),first);
        service.submit(user.playerId(),first.publishAs("ONE"));
        assertTrue(service.submit(user.playerId(),run(111,1,190000,1,1,1,false)).newlyUnlocked().isEmpty());
        RunSubmission third=run(112,1,200000,1,1,1,true);
        var pool=Executors.newFixedThreadPool(4);
        int awards=0;
        try {
            var tasks=java.util.stream.IntStream.range(0,8).<Callable<SubmissionResult>>mapToObj(i->()->service.submit(user.playerId(),third)).toList();
            for(var future:pool.invokeAll(tasks)) awards+=future.get().newlyUnlocked().contains("THREE_CLEARS")?1:0;
        } finally { pool.shutdownNow(); }
        assertEquals(1,awards);
        assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM game_runs WHERE player_id = ? AND start_stage = 1",Integer.class,user.playerId()));
        assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM player_achievements WHERE player_id = ? AND achievement_id = 'THREE_CLEARS'",Integer.class,user.playerId()));
        assertTrue(service.submit(user.playerId(),third).newlyUnlocked().isEmpty());
    }

    @Test @Order(13) void oldRecordsBackfillNewGoalsWithoutChangingExistingAchievementsAndSurviveRestart() throws Exception {
        PlayerCredentials user=service.register();
        for(int i=1;i<=3;i++) db.update("INSERT INTO game_runs(id,player_id,initials,rules_version,start_stage,duration_ms,damage_taken,potions_used,retries,published,created_at) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                UUID.randomUUID().toString(),user.playerId(),"OLD",11,1,i==1?120000:180000,1,1,1,false,i*1000L);
        db.update("INSERT INTO player_achievements(player_id,achievement_id,unlocked_at) VALUES (?,?,?)",user.playerId(),"FIRST_CLEAR",500L);
        var response=request("GET","/api/achievements",user,null);
        assertEquals(200,response.statusCode());
        assertTrue(response.body().contains("SPEED_CLEAR"));
        assertTrue(response.body().contains("THREE_CLEARS"));
        var earned=service.achievements(user.playerId());
        assertEquals(6,earned.size());
        assertEquals(3,earned.stream().filter(Achievement::unlocked).count());
        assertEquals("1970-01-01T00:00:01Z",earned.stream().filter(a->a.id().equals("SPEED_CLEAR")).findFirst().orElseThrow().unlockedAt());
        assertEquals("1970-01-01T00:00:03Z",earned.stream().filter(a->a.id().equals("THREE_CLEARS")).findFirst().orElseThrow().unlockedAt());
        assertEquals(500L,db.queryForObject("SELECT unlocked_at FROM player_achievements WHERE player_id = ? AND achievement_id = 'FIRST_CLEAR'",Long.class,user.playerId()));
        context.close(); start();
        assertEquals(earned,service.achievements(user.playerId()));
        assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM game_runs WHERE player_id = ?",Integer.class,user.playerId()));
        assertEquals(3,db.queryForObject("SELECT COUNT(*) FROM player_achievements WHERE player_id = ?",Integer.class,user.playerId()));
    }

    @Test @Order(14) void ownPublicRecordsKeepGlobalRanksEvenOutsideTopTen() throws Exception {
        PlayerCredentials a=service.register(),b=service.register(),empty=service.register();
        for(int i=0;i<12;i++) {
            service.submit(b.playerId(),run(113,1,10000+i*1000,1,1,1,true).publishAs("OTH"));
            service.submit(a.playerId(),run(113,1,90000+i*1000,1,1,1,true).publishAs("OWN"));
        }
        service.submit(a.playerId(),run(113,1,1000,1,1,1,false));
        service.submit(a.playerId(),run(113,2,2000,1,1,1,true));
        service.submit(a.playerId(),run(114,1,3000,1,1,1,true));
        Board mine=service.leaderboard(a.playerId(),113,1,10,true);
        assertEquals(10,mine.entries().size());
        assertEquals(java.util.stream.IntStream.rangeClosed(13,22).boxed().toList(),mine.entries().stream().map(Entry::rank).toList());
        assertTrue(mine.entries().stream().allMatch(e->e.playerId().equals(a.playerId())));
        assertEquals(90000,mine.personalBest().durationMillis());
        assertEquals(13,mine.personalBest().rank());
        assertEquals(List.of(13,14,15),service.leaderboard(a.playerId(),113,1,3,true).entries().stream().map(Entry::rank).toList());
        assertTrue(service.leaderboard(a.playerId(),113,1,10).entries().stream().allMatch(e->e.playerId().equals(b.playerId())));
        assertTrue(service.leaderboard(empty.playerId(),113,1,10,true).entries().isEmpty());
        assertNull(service.leaderboard(empty.playerId(),113,1,10,true).personalBest());
        var response=request("GET","/api/leaderboard?rulesVersion=113&startStage=1&mine=true",a,null);
        assertEquals(200,response.statusCode());
        assertTrue(response.body().contains("\"rank\":13"));
        assertFalse(response.body().contains(b.playerId()));
        assertFalse(response.body().contains("OTH"));
        assertTrue(response.body().contains("OWN"));
    }

    @Test @Order(15) void ownRecordsRequireAuthenticationAndDefaultScopeStaysPublic() throws Exception {
        assertEquals(401,request("GET","/api/leaderboard?mine=true",null,null).statusCode());
        assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.leaderboard(null,113,1,10,true));
        assertEquals(200,request("GET","/api/leaderboard?rulesVersion=113",null,null).statusCode());
        assertEquals(200,request("GET","/api/leaderboard?rulesVersion=113&mine=false",null,null).statusCode());
        assertEquals(400,request("GET","/api/leaderboard?mine=invalid",null,null).statusCode());
    }
}
