package com.example.pixelgame;

import java.util.ArrayList;

import java.util.HashSet;
import java.util.IdentityHashMap;

import com.badlogic.gdx.ApplicationAdapter;

import com.badlogic.gdx.Gdx;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;

import com.badlogic.gdx.audio.Music;

import com.badlogic.gdx.graphics.OrthographicCamera;

import com.badlogic.gdx.graphics.Texture;

import com.badlogic.gdx.graphics.Texture.TextureFilter;

import com.badlogic.gdx.graphics.g2d.BitmapFont;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

import com.badlogic.gdx.math.MathUtils;

import com.badlogic.gdx.math.Rectangle;

import com.badlogic.gdx.math.Vector2;

import com.badlogic.gdx.utils.ScreenUtils;

import com.badlogic.gdx.utils.viewport.FitViewport;

import com.badlogic.gdx.utils.viewport.Viewport;

public class Main extends ApplicationAdapter {

    // Development overlay only; combat collision checks run independently.
    private static final boolean DEBUG_ATTACK_BOUNDS = false;
    private final CombatFeedback feedback = new CombatFeedback();
    private final GoldDrops goldDrops=new GoldDrops();
    private float trainingRespawn;
    private final RegionGuide regionGuide = new RegionGuide();
    private final WorldGimmicks gimmicks=new WorldGimmicks();
    private final ArrayList<Rectangle> solidFloors=new ArrayList<>();
    private boolean viewingMap;
    private final CameraLook cameraLook = new CameraLook();
    private final StageScenery stageScenery = new StageScenery();
    private final ExplorationMap exploration=new ExplorationMap();
    private final EnemyAttackView enemyAttackView = new EnemyAttackView();
    private final ArrayList<Enemy> guardians = new ArrayList<>();
    private int lastAttackSequence = -1, lastSkillSequence = -1;
    private GameAudio gameAudio;

    private static final int STAGE_TUTORIAL = 0;
    private static final float TUTORIAL_WORLD_WIDTH = StageLayout.width(0);
    private KeyBindings.Action waitingForKey;
    private String keyMessage = "클릭해 키 변경 / 아래 키: 짧게 떼면 내려가기 / 길게 누르면 아래 보기";
    private boolean settingsFromPause;
    private GameSettings options=new GameSettings();
    private final SettingsView settingsView=new SettingsView();
    private boolean focused=true;
    private boolean displayChangeFailed;
    private FreeTypeFontGenerator fontGenerator;
    private OrthographicCamera uiCamera;
    private Viewport uiViewport;
    private Enemy trainingTarget;
    private static final int STAGE_ONE = 1;

    private static final int STAGE_TWO = 2;

    private static final int STAGE_THREE = 3;

    private static final int STAGE_GODDESS_CHURCH = 4;

    private static final float VIEW_WIDTH = 640f;

    private static final float VIEW_HEIGHT = 360f;

    private static final float STAGE_ONE_WORLD_WIDTH = StageLayout.width(1);

    private static final float STAGE_TWO_WORLD_WIDTH = StageLayout.width(2);

    private static final float STAGE_THREE_WORLD_WIDTH = StageLayout.width(3);

    private static final float GODDESS_CHURCH_WORLD_WIDTH = StageLayout.width(4);

    private static final float WORLD_HEIGHT = 360f;

    private static final float GROUND_Y = 60f;


    private static final float PLATFORM_TILE_WIDTH = 96f;

    private static final float PLATFORM_TILE_HEIGHT = 18f;

    private enum GameMode { PLAYING, PAUSED, MENU, GAME_OVER, CLEARED }

    private enum MenuPage { MAIN, STAGE_SELECT, SETTINGS, CONTROLS, ONLINE }
    private OnlineService online;
    private final OnlineScreen onlineScreen = new OnlineScreen();
    private boolean onlineFromResult;

    private GameMode gameMode = GameMode.MENU;

    private MenuPage menuPage = MenuPage.MAIN;
    private final LobbyView lobbyView=new LobbyView();
    private int lobbySelection, lobbyMouseX=-1, lobbyMouseY=-1;

    private static final int ATTACK_PRICE = ProgressionBalance.ATTACK_PRICE;

    private static final int HEALTH_PRICE = ProgressionBalance.HEALTH_PRICE;

    private static final int HEAL_POTION_PRICE = ProgressionBalance.HEAL_PRICE;

    private static final int ATTACK_POTION_PRICE = ProgressionBalance.BUFF_PRICE;


    // 한 번의 플레이 동안 유지되고 종료되면 모두 초기화된다.

    private int gold = 0;

    private int attackLevels = 0;

    private int healthLevels = 0;

    private int healPotions = 0;

    private int attackPotions = 0, speedPotions=0;
    private int shopSelection;
    private int shopPointerX,shopPointerY;
    private float savedHasteTime;

    private int savedHealth = GameBalance.BASE_HEALTH;

    private float savedBuffTime = 0f;

    private boolean shopOpen = false;

    private boolean inventoryOpen = false;

    private String shopMessage = "";

    private float shopMessageTimer = 0f;

    private float merchantAnimationTime = 0f;

    private MoonAtlas moonRelics,worldProps;
    private float moonTime;


    private Texture merchantInteractIcon;

    private Texture goldIcon;

    private Texture attackUpgradeIcon;

    private Texture healthUpgradeIcon;

    private Texture healPotionIcon;

    private Texture attackPotionIcon;
    private Texture speedPotionIcon;

    private Texture mainMenuBackgroundTexture;

    private BitmapFont uiFont;

    private OrthographicCamera camera;

    private Viewport viewport;

    private ShapeRenderer shapeRenderer;

    private ReadabilityBatch spriteBatch;
    private GameHud gameHud;
    private UiTheme uiTheme;
    private InventoryView inventoryView;
    private String inventoryMessage = "";
    private float inventoryMessageTimer;
    private boolean inventoryMessageSuccess;
    private int previewStage = 1;
    private JourneyView journeyView;
    private final TutorialGuide tutorial = new TutorialGuide();
    private RunStats runStats = new RunStats();
    private ClearRecords clearRecords;
    private StageCheckpoint checkpoint, retryCheckpoint;
    private RunStats retryStats;
    private int retryTutorialStep = TutorialGuide.LESSON_COUNT;
    private ShopView shopView;
    private ResultView resultView;
    private RewardView rewardView;
    private final ArrayList<StageReward> runRewards = new ArrayList<>();
    private boolean rewardOpen;
    private int rewardSelection, rewardDestination, resultPage;
    private String rewardStageMessage;
    private PauseView pauseView;
    private final GameControls gameControls = new GameControls();
    private int pendingPauseAction;
    private int pauseSelection, pauseReturnSelection;
    private int pauseMouseX=-1, pauseMouseY=-1;
    private static final boolean DEBUG_STAGE_SKIP = Boolean.getBoolean("deadlight.debug");
    private RunResult lastResult;
    private int runDefeated, runGoldEarned;
    private final StageTransition stageTransition = new StageTransition();
    private int pendingStage;
    private String pendingStageMessage;
    private boolean shopMessageSuccess;
    private int shopLastPurchase = -1;

    private int currentStage = STAGE_ONE;

    private Texture backgroundTexture;

    private Texture groundTileTexture;

    // 스테이지 1

    private Texture stage1BackgroundTexture;

    private Texture stage1GroundTileTexture;

    // 스테이지 2

    private Texture stage2BackgroundTexture;

    private Texture stage2GroundTileTexture;

    // 스테이지 3

    private Texture stage3BackgroundTexture;

    private Texture stage3GroundTileTexture;

    // 여신의 교회

    private Texture goddessChurchBackgroundTexture;

    private Texture goddessChurchGroundTileTexture;

    private Texture platformTileTexture;
    private final IdentityHashMap<Texture, TerrainTile> terrainTiles = new IdentityHashMap<>();
    private GroundArt groundArt;

    private Music backgroundMusic, bossMusic;
    private float bossMusicMix;

    private boolean musicMuted = false;
    private Preferences preferences;
    private float musicVolume = .25f, effectsVolume = 1f;
    private boolean showScreenControls = false;

    private Player player;

    private FallenGod fallenGod;

    private final ArrayList<Enemy> enemies =

            new ArrayList<>();

    private final HashSet<Enemy> enemiesHitThisAttack =

            new HashSet<>();

    private final ArrayList<Rectangle> platforms =

            new ArrayList<>();

    private boolean bossHitThisAttack = false;
    private final HashSet<Enemy> enemiesHitThisSkill = new HashSet<>();
    private boolean bossHitThisSkill;
    private LamplighterEncounter lamplighter;
    private boolean lamplighterHitThisAttack,lamplighterHitThisSkill;
    private SideBossEncounter sideBoss;
    private boolean sideBossHitThisAttack,sideBossHitThisSkill;

    @Override

    public void create() {
        preferences = Gdx.app.getPreferences("deadlight.settings");
        options.load(preferences);GameSettings.current=options;
        syncSettingAliases();

        KeyBindings.load();
        camera = new OrthographicCamera();

        viewport = new FitViewport(

                VIEW_WIDTH,

                VIEW_HEIGHT,

                camera

        );

        shapeRenderer = new ShapeRenderer();

        spriteBatch = new ReadabilityBatch();
        gameHud = new GameHud();
        uiTheme = new UiTheme();
        inventoryView = new InventoryView(uiTheme);
        journeyView = new JourneyView(uiTheme);
        clearRecords = new ClearRecords(Gdx.app.getPreferences("deadlight.records"));
        shopView = new ShopView();
        resultView = new ResultView();
        rewardView = new RewardView(uiTheme);
        pauseView = new PauseView();
        online = new OnlineService();

        uiCamera = new OrthographicCamera();
        uiViewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, uiCamera);
        uiCamera.position.set(VIEW_WIDTH / 2f, VIEW_HEIGHT / 2f, 0f); uiCamera.update();
        fontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/NanumGothic-Regular.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter parameter = new FreeTypeFontGenerator.FreeTypeFontParameter();
        parameter.size = UiTypography.RASTER_PIXELS; parameter.incremental = true;
        parameter.shadowOffsetX = 0; parameter.shadowOffsetY = 2;
        parameter.shadowColor.set(0f, 0f, 0f, .65f);
        parameter.borderWidth = 1.4f;
        parameter.borderColor.set(.95f, .97f, 1f, 1f);
        parameter.minFilter = parameter.magFilter = TextureFilter.Linear;
        uiFont = fontGenerator.generateFont(parameter);
        // Rounding each scaled glyph separately shifts characters off their shared baseline.
        uiFont.setUseIntegerPositions(false);

        UiTypography.size(uiFont, .9f);

        loadTextures();

        loadShopTextures();

        loadMainMenuTextures();

        loadBackgroundMusic();
        gameAudio = new GameAudio();
        gameAudio.effects(effectiveEffects());

        createPlatforms();

        createGameObjects();

        camera.position.set(

                VIEW_WIDTH / 2f,

                WORLD_HEIGHT / 2f,

                0f

        );

        camera.update();
        applySettings(true);

    }

    private void loadTextures() {
        stage1BackgroundTexture = new Texture("art/grotto.png");
        stage2BackgroundTexture = new Texture("art/rampart.png");
        stage3BackgroundTexture = new Texture("art/orchard.png");
        goddessChurchBackgroundTexture = new Texture("art/cathedral.png");
        for(Texture bg:new Texture[]{stage1BackgroundTexture,stage2BackgroundTexture,stage3BackgroundTexture,goddessChurchBackgroundTexture})
            bg.setFilter(TextureFilter.Linear,TextureFilter.Linear);
        MoonAtlas terrain=MoonAtlas.acquire("art/terrain.png",3,2);
        try {
            stage1GroundTileTexture=terrain.croppedTexture(0);
            stage2GroundTileTexture=terrain.croppedTexture(1);
            stage3GroundTileTexture=terrain.croppedTexture(2);
            goddessChurchGroundTileTexture=terrain.croppedTexture(3);
            platformTileTexture=terrain.croppedTexture(4);
            Texture[] ground={stage1GroundTileTexture,stage2GroundTileTexture,stage3GroundTileTexture,goddessChurchGroundTileTexture,platformTileTexture};
            for(int i=0;i<ground.length;i++)terrainTiles.put(ground[i],new TerrainTile(ground[i],terrain.surfaceRow(i)));
        }finally{terrain.close();}
        selectStageTextures();
    }

    private void loadShopTextures() {
        moonRelics=MoonAtlas.acquire("art/relics.png",4,3);
        worldProps=MoonAtlas.acquire("art/world-props.png",4,2,.5625f);
        merchantInteractIcon=moonRelics.croppedTexture(7);
        goldIcon=moonRelics.croppedTexture(6);
        attackUpgradeIcon=moonRelics.croppedTexture(8);
        healthUpgradeIcon=moonRelics.croppedTexture(9);
        try(MoonAtlas heal=MoonAtlas.acquire("art/potion-heal-red-v1.png",1,1)){healPotionIcon=heal.croppedTexture(0);}
        attackPotionIcon=moonRelics.croppedTexture(5);
        try(MoonAtlas haste=MoonAtlas.acquire("art/potion-haste-v1.png",1,1)){speedPotionIcon=haste.croppedTexture(0);}
    }

    private void loadMainMenuTextures() {
        mainMenuBackgroundTexture = new Texture("art/title.png");
        mainMenuBackgroundTexture.setFilter(TextureFilter.Linear,TextureFilter.Linear);
    }

    private void selectStageTextures() {

        if (currentStage == STAGE_TUTORIAL) {
            backgroundTexture = stage1BackgroundTexture;
            groundTileTexture = stage3GroundTileTexture;
        } else if (currentStage == STAGE_GODDESS_CHURCH) {

            backgroundTexture =

                    goddessChurchBackgroundTexture;

            groundTileTexture =

                    goddessChurchGroundTileTexture;

        } else if (currentStage == STAGE_TWO) {

            backgroundTexture =

                    stage2BackgroundTexture;

            groundTileTexture =

                    stage2GroundTileTexture;

        } else if (currentStage == STAGE_THREE) {

            backgroundTexture =

                    stage3BackgroundTexture;

            groundTileTexture =

                    stage3GroundTileTexture;

        } else {

            backgroundTexture =

                    stage1BackgroundTexture;

            groundTileTexture =

                    stage1GroundTileTexture;

        }

    }

    private void loadBackgroundMusic() {

        backgroundMusic =

                Gdx.audio.newMusic(

                        Gdx.files.internal(

                                "music/stage1_bgm.mp3"

                        )

                );

        backgroundMusic.setLooping(true);

        applyMusicVolume();

        backgroundMusic.play();
        bossMusic = Gdx.audio.newMusic(Gdx.files.internal("music/boss_ritual.wav"));
        bossMusic.setLooping(true);
        bossMusic.setVolume(0);

    }

    private void createGameObjects() {
        viewingMap=false;
        cameraLook.reset();
        enemiesHitThisSkill.clear(); enemiesHitThisAttack.clear();
        bossHitThisAttack = bossHitThisSkill = false;
        lamplighterHitThisAttack=lamplighterHitThisSkill=false;
        sideBossHitThisAttack=sideBossHitThisSkill=false;
        lastAttackSequence = lastSkillSequence = -1;
        enemies.clear(); guardians.clear(); regionGuide.enter(currentStage);
        player = new Player(currentStage == STAGE_GODDESS_CHURCH ? 150 : 100, GROUND_Y);
        player.configureWorld(solidFloors,StageLayout.bottom(currentStage),StageLayout.top(currentStage));
        exploration.visit(currentStage,player);
        fallenGod = currentStage == STAGE_GODDESS_CHURCH
                ? new FallenGod(780,GROUND_Y,GODDESS_CHURCH_WORLD_WIDTH) : null;
        trainingTarget = null;
        goldDrops.clear();trainingRespawn=0;
        if (currentStage == STAGE_TUTORIAL) {
            trainingTarget = new Enemy(365,GROUND_Y); trainingTarget.setTrainingDummy(); enemies.add(trainingTarget);
        } else {
            for (StageLayout.Spawn spawn : StageLayout.enemies(currentStage)) {
                Enemy enemy = spawn.create();enemy.scaleForStage(currentStage); enemy.configureWorld(solidFloors,platforms,StageLayout.bottom(currentStage)); enemies.add(enemy);
                if(enemy.isFlying()||enemy.isRanged()){
                    ArrayList<Rectangle> obstacles=new ArrayList<>(solidFloors);obstacles.addAll(platforms);enemy.setWorldSolids(obstacles);
                }
                if (enemy.isGuardian()) guardians.add(enemy);
            }
        }

        // 새 스테이지에서도 이전 강화/체력/버프를 이어받는다.

        player.restoreRunStats(attackLevels, healthLevels, savedHealth, savedBuffTime, rewardHealthBonus());player.restoreHaste(savedHasteTime);
        feedback.reset(player.getHealthRatio());
        if(gameAudio!=null)gameAudio.resetWorld(player);

    }

    private void createPlatforms() {
        platforms.clear();
        platforms.addAll(StageLayout.platforms(currentStage));
        solidFloors.clear();solidFloors.addAll(StageLayout.floors(currentStage));
        gimmicks.enter(currentStage,platforms);
        if(lamplighter!=null)lamplighter.close();
        lamplighter=currentStage==STAGE_TWO?new LamplighterEncounter(solidFloors):null;
        if(sideBoss!=null)sideBoss.close();
        SideBossArena arena=SideBossArena.forStage(currentStage);
        sideBoss=arena!=null?new SideBossEncounter(arena,solidFloors):null;
    }

    private int remainingGuardians() {
        int remaining = 0;
        for (Enemy enemy : guardians) if (enemy.getHealth() > 0) remaining++;
        return remaining;
    }

    private void updateRegionGuide(float delta) {
        regionGuide.update(delta, player);
        StageLayout.Supply supply;
        while ((supply = regionGuide.takeCollected()) != null) {
            playAudio(GameAudio.Cue.SUPPLY);
            awardGold(supply.gold());
            healPotions += supply.heals(); attackPotions += supply.powers();speedPotions+=supply.powers();
            String item = supply.heals() > 0 ? "회복 물약 +"+supply.heals()
                    : supply.powers() > 0 ? "공격·신속 물약 +"+supply.powers() : "숨겨진 보급품";
            regionGuide.notice(item, "골드 +"+supply.gold()+" / 높은 길 탐색 보상");
        }
    }

    @Override
    public void render() {
        float deltaTime = Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f);
        online.update(Math.min(Gdx.graphics.getDeltaTime(), .1f), gameMode == GameMode.MENU || gameMode == GameMode.CLEARED || gameMode == GameMode.GAME_OVER);
        if(gameMode != GameMode.PAUSED) moonTime += deltaTime;
        if (gameMode == GameMode.PLAYING)
            inventoryMessageTimer = Math.max(0, inventoryMessageTimer - deltaTime);
        if (gameMode == GameMode.PAUSED) {
            updatePauseInput();
        } else if (gameMode == GameMode.PLAYING) {
            if (!shopOpen && !inventoryOpen && !rewardOpen && !stageTransition.active()) {
                feedback.update(Math.min(Gdx.graphics.getDeltaTime(), .1f), player.getHealthRatio());
            }
            if (stageTransition.active()) {
                if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) pauseGame();
                else advanceStageTransition(Math.min(Gdx.graphics.getDeltaTime(), .1f));
            } else if (rewardOpen) updateRewardInput();
            else if (shopOpen) updateShopInput(deltaTime);
            else if (inventoryOpen) updateInventoryInput();
            else updateGame(deltaTime);
        } else updateMenuInput();

        updateAudio(Math.min(Gdx.graphics.getDeltaTime(),.1f));
        if (gameMode == GameMode.PLAYING || gameMode == GameMode.PAUSED) {
            if (gameMode == GameMode.PLAYING) updateCamera();
            drawGame();
            if (gameMode == GameMode.PAUSED) drawPause();
        } else drawMenuScreen();
    }

    private void playAudio(GameAudio.Cue cue){
        if(gameAudio!=null){gameAudio.effects(effectiveEffects());gameAudio.play(cue);}
    }

    private void audioHit(boolean thrust,boolean critical,boolean heavy){
        if(gameAudio!=null){gameAudio.effects(effectiveEffects());gameAudio.hit(thrust,critical,heavy);}
    }

    private void updateAudio(float dt){
        boolean inWorld=gameMode==GameMode.PLAYING||gameMode==GameMode.PAUSED;
        boolean active=gameMode==GameMode.PLAYING&&!viewingMap&&!shopOpen&&!inventoryOpen&&!rewardOpen&&!stageTransition.active();
        if(gameAudio!=null){
            gameAudio.effects(effectiveEffects());
            gameAudio.update(dt,active,player,enemies,fallenGod,lamplighter,sideBoss,gimmicks);
        }
        boolean fight=inWorld&&((fallenGod!=null&&fallenGod.isAlive())||(lamplighter!=null&&lamplighter.boss.active())||(sideBoss!=null&&sideBoss.boss.active()));
        float target=fight?1:0;
        bossMusicMix+=Math.signum(target-bossMusicMix)*Math.min(Math.abs(target-bossMusicMix),dt/1.1f);
        if(bossMusic!=null){
            if(bossMusicMix>0&&!bossMusic.isPlaying())bossMusic.play();
            else if(bossMusicMix==0&&bossMusic.isPlaying())bossMusic.stop();
        }
        applyMusicVolume();
    }

    private void pauseGame() {
        playAudio(GameAudio.Cue.UI_CONFIRM);
        viewingMap=false;
        cameraLook.cancelHold();
        player.clearActionInput();
        pendingPauseAction = 0;
        pauseSelection = pauseReturnSelection = 0;
        syncPausePointer();
        gameMode = GameMode.PAUSED;
    }

    private void applyPauseAction(int row) {
        playAudio(GameAudio.Cue.UI_CONFIRM);
        if (pendingPauseAction != 0) {
            if (row == 0) { pendingPauseAction = 0; pauseSelection = pauseReturnSelection; }
            else if (row == 1) {
                int action = pendingPauseAction;
                pendingPauseAction = 0;
                if (action == 1) restartGame(); else returnToMainMenu();
            }
        } else if (row == 0) gameMode = GameMode.PLAYING;
        else if (row == 1) { pendingPauseAction = 1; pauseReturnSelection = row; pauseSelection = 0; }
        else if (row == 2) { settingsFromPause = true; menuPage = MenuPage.SETTINGS; gameMode = GameMode.MENU; }
        else if (row == 3) { pendingPauseAction = 2; pauseReturnSelection = row; pauseSelection = 0; }
        syncPausePointer();
    }

    private void syncPausePointer() { pauseMouseX=Gdx.input.getX(); pauseMouseY=Gdx.input.getY(); }

    private void updatePauseInput() {
        int count=pendingPauseAction==0?4:2;
        int mx=Gdx.input.getX(),my=Gdx.input.getY();
        // A stationary cursor must not override the current keyboard selection.
        if(mx!=pauseMouseX||my!=pauseMouseY){
            for(int row=0;row<count;row++)if(isMouseInside(PauseView.buttonBounds(screenLeft(),row)))pauseSelection=row;
            syncPausePointer();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (pendingPauseAction != 0) applyPauseAction(0);
            else gameMode = GameMode.PLAYING;
            return;
        }
        boolean previous=Gdx.input.isKeyJustPressed(Input.Keys.UP)||Gdx.input.isKeyJustPressed(Input.Keys.W)
                ||pendingPauseAction!=0&&Gdx.input.isKeyJustPressed(Input.Keys.LEFT);
        boolean next=Gdx.input.isKeyJustPressed(Input.Keys.DOWN)||Gdx.input.isKeyJustPressed(Input.Keys.S)
                ||pendingPauseAction!=0&&Gdx.input.isKeyJustPressed(Input.Keys.RIGHT);
        if(previous)pauseSelection=Math.floorMod(pauseSelection-1,count);
        if(next)pauseSelection=(pauseSelection+1)%count;
        if(previous||next)playAudio(GameAudio.Cue.UI_STEP);
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            applyPauseAction(pauseSelection);
            return;
        }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;
        for (int row = 0; row < count; row++) {
            if (isMouseInside(PauseView.buttonBounds(screenLeft(), row))) {
                pauseSelection=row;
                applyPauseAction(row); return;
            }
        }
    }

    private void drawPause() {
        uiViewport.apply();
        spriteBatch.setProjectionMatrix(uiCamera.combined);
        spriteBatch.begin();
        pauseView.draw(spriteBatch, uiFont, screenLeft(), pendingPauseAction, pauseSelection,
                Gdx.input.isButtonPressed(Input.Buttons.LEFT)&&isMouseInside(PauseView.buttonBounds(screenLeft(),pauseSelection)));
        spriteBatch.end();
    }

    private void updateGame(float deltaTime) {
        // Esc remains responsive even while Tab is holding the map open.
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) { pauseGame(); return; }
        if (currentStage == STAGE_TUTORIAL) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.TAB)
                    || (tutorial.finished() && Gdx.input.isKeyJustPressed(Input.Keys.ENTER))) {
                beginStageTransition(STAGE_ONE, "모험을 시작합니다."); return;
            }
        }
        viewingMap=currentStage>=1&&currentStage<=3&&Gdx.input.isKeyPressed(Input.Keys.TAB);
        if(viewingMap){player.clearActionInput();return;}
        updateMusicInput();
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT) && isMouseInside(GameHud.pauseBounds(screenLeft()))) {
            pauseGame(); return;
        }
        if (KeyBindings.justPressed(KeyBindings.Action.INVENTORY) ||
                (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT) && isMouseInside(GameHud.inventoryBounds(screenLeft())))) {
            player.clearActionInput(); inventoryOpen = true; return;
        }
        if (currentStage == STAGE_TUTORIAL && tutorial.visible() && !tutorial.finished()
                && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)
                && isMouseInside(JourneyView.skipBounds(tutorialPanelLeft(),tutorialPanelOffsetY()))) {
            tutorial.skip(); beginStageTransition(STAGE_ONE, "모험을 시작합니다."); return;
        }
        if(currentStage==STAGE_TUTORIAL&&Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)){
            if(isMouseInside(JourneyView.previousBounds(tutorialPanelLeft()))){tutorial.previous(player);return;}
            if(isMouseInside(JourneyView.nextBounds(tutorialPanelLeft()))){tutorial.next(player);return;}
        }
        merchantAnimationTime += deltaTime;
        if (isNearMerchant() && (KeyBindings.justPressed(KeyBindings.Action.INTERACT) ||
                (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT) && isMouseInsideWorld(merchantIconBounds())))) {
            player.clearActionInput(); shopOpen = true;shopSelection=0;shopPointerX=Gdx.input.getX();shopPointerY=Gdx.input.getY(); shopMessage = ""; shopMessageTimer = 0; return;
        }
        if (KeyBindings.justPressed(KeyBindings.Action.HEAL)) useHealPotion();
        if (KeyBindings.justPressed(KeyBindings.Action.POWER)) useAttackPotion();
        if (KeyBindings.justPressed(KeyBindings.Action.HASTE)) useHastePotion();
        // Stopwatch uses real active frame time, independent of the physics delta clamp.
        if (currentStage != STAGE_TUTORIAL) runStats.advance(Gdx.graphics.getDeltaTime());
        if (showScreenControls) gameControls.update(player);
        else player.setScreenInput(false, false, false, false, false);
        player.captureActionInput();
        awardGold(goldDrops.update(deltaTime,player,solidFloors,platforms,StageLayout.bottom(currentStage)));
        if (feedback.stopped()) return;
        int interruptionsBeforeCombat = player.getInterruptedSkillCount();
        int attacksBefore = player.getAttackCount(), skillsBefore = player.getSkillCount(), dashesBefore = player.getDashCount(),jumpsBefore=player.getJumpCount();
        gimmicks.beforePhysics(deltaTime,player);
        int healthBeforeCombat = player.getHealth();
        player.update(deltaTime, platforms, getCurrentWorldWidth());
        if(player.getAttackCount()>attacksBefore)feedback.action(KeyBindings.Action.ATTACK);
        if(player.getSkillCount()>skillsBefore)feedback.action(KeyBindings.Action.SKILL);
        if(player.getDashCount()>dashesBefore)feedback.action(KeyBindings.Action.DASH);
        if(player.getJumpCount()>jumpsBefore)feedback.action(KeyBindings.Action.JUMP);
        gimmicks.afterPhysics(player);
        exploration.visit(currentStage,player);
        if(lamplighter!=null&&KeyBindings.justPressed(KeyBindings.Action.INTERACT)&&lamplighter.tryStart(player))
            regionGuide.notice("등불 감시탑의 시련","창과 등불의 궤적을 피해 움직이세요","체력이 절반 아래로 내려가면 공격이 빨라집니다");
        if(sideBoss!=null&&KeyBindings.justPressed(KeyBindings.Action.INTERACT)&&sideBoss.tryStart(player))
            regionGuide.notice(sideBoss.arena.room()+"의 시련",sideBoss.arena.roots()?"뿌리와 돌진을 뛰어넘어 피하세요":"도약과 낙하 바늘의 경로를 피해 움직이세요","공격 뒤 빈틈에 반격하세요");
        checkSkillAttack();
        if (currentStage != STAGE_TUTORIAL) runStats.actions(player.getAttackCount() - attacksBefore, player.getSkillCount() - skillsBefore,
                player.getDashCount() - dashesBefore);
        Rectangle combatView=camera==null?null:new Rectangle(camera.position.x-VIEW_WIDTH/2,camera.position.y-VIEW_HEIGHT/2,VIEW_WIDTH,VIEW_HEIGHT);
        for (Enemy enemy : enemies) {
            enemy.setRangedVisible(combatView==null||combatView.overlaps(enemy.getBounds()));
            enemy.update(deltaTime, player, getCurrentWorldWidth());
            if(enemy.takeShotFired())playAudio(GameAudio.Cue.SHOT);
        }
        if (fallenGod != null) fallenGod.update(deltaTime, player);
        if(lamplighter!=null)lamplighter.update(deltaTime,player);
        if(sideBoss!=null)sideBoss.update(deltaTime,player);
        int damageTaken = healthBeforeCombat - player.getHealth();
        if (damageTaken > 0) {
            runStats.damage(damageTaken);
            feedback.hit(player.getCenterX(), player.getY() + 35, damageTaken, true);
            feedback.health(player.getHealthRatio());
            playAudio(GameAudio.Cue.HURT);
        }
        if (player.getInterruptedSkillCount() > interruptionsBeforeCombat) feedback.skillInterrupted();
        checkPlayerAttack();
        if (currentStage != STAGE_TUTORIAL && player.isAlive()) updateRegionGuide(deltaTime);
        if(gimmicks.takeHealedNotice()){playAudio(GameAudio.Cue.HEAL);regionGuide.notice("회복 우물","체력 +30 · 우물의 빛이 사라졌습니다");}
        claimLamplighterReward();
        claimSideBossReward();
        if (currentStage == STAGE_TUTORIAL) {
            if (trainingTarget != null && trainingTarget.getHealth() <= 0) tutorial.targetDefeated();
            tutorial.update(player, deltaTime);
            if(trainingTarget!=null&&trainingTarget.getHealth()<=0){
                trainingRespawn+=deltaTime;
                if(trainingRespawn>=1.4f){
                    enemies.remove(trainingTarget);trainingTarget.dispose();
                    trainingTarget=new Enemy(365,GROUND_Y);trainingTarget.setTrainingDummy();enemies.add(trainingTarget);trainingRespawn=0;
                }
            }
        }
        for (Enemy enemy : enemies) {
            int reward = enemy.claimGoldReward();
            if (reward > 0) {
                Rectangle body=enemy.getBounds();goldDrops.spawn(reward,enemy.getCenterX(),body.y+body.height*.6f);runDefeated++;
            }
        }
        if (!player.isAlive()) { finishRun(GameMode.GAME_OVER); return; }
        if (fallenGod != null && fallenGod.isDefeatedComplete()) { finishRun(GameMode.CLEARED); return; }
        checkStageChange();
    }

    private void claimLamplighterReward(){
        if(lamplighter==null||!player.isAlive()||!lamplighter.boss.claimReward())return;
        goldDrops.spawn(Lamplighter.GOLD,lamplighter.boss.cx(),lamplighter.boss.body.y+45);runDefeated++;
        player.upgradeAttack();attackLevels++;healPotions++;
        regionGuide.notice("등불지기 격파","공격력 +1 · 회복 포션 +1","떨어진 재화는 잠시 후 자동 획득합니다");
    }

    private void claimSideBossReward(){
        if(sideBoss==null||!player.isAlive()||!sideBoss.boss.claimReward())return;
        goldDrops.spawn(sideBoss.arena.gold(),sideBoss.boss.cx(),sideBoss.boss.body.y+45);runDefeated++;
        player.upgradeAttack();attackLevels++;
        if(sideBoss.arena.roots())healPotions++;else attackPotions++;
        regionGuide.notice(sideBoss.arena.name()+" 격파","공격력 +1 · "+(sideBoss.arena.roots()?"회복 포션":"공격 포션")+" +1","떨어진 재화는 잠시 후 자동 획득합니다");
    }
    private void awardGold(int amount){
        if(amount<=0)return;
        playAudio(GameAudio.Cue.COIN);
        gold+=amount;runGoldEarned+=amount;
        feedback.goldCollected(amount,player.getCenterX(),player.getY()+25);
    }

    private void checkStageChange() {
        if (currentStage == STAGE_TUTORIAL || currentStage == STAGE_GODDESS_CHURCH) return;

        float currentStageWidth =

                getCurrentWorldWidth();

        boolean reachedStageEnd =

                player.getX()

                        >= currentStageWidth - 100f;

        boolean testKeyPressed = DEBUG_STAGE_SKIP &&
                Gdx.input.isKeyJustPressed(

                        Input.Keys.N

                );

        if (!testKeyPressed && (remainingGuardians() > 0 || player.getY() > GROUND_Y + 12)) return;
        if (!reachedStageEnd && !testKeyPressed) {

            return;

        }
        if(goldDrops.pending()>0)return;

        if (currentStage == STAGE_ONE) {

            changeStage(

                    STAGE_TWO,

                    "성벽 스테이지 시작!"

            );

        } else if (currentStage == STAGE_TWO) {

            changeStage(

                    STAGE_THREE,

                    "어두운 전장 스테이지 시작!"

            );

        } else if (currentStage == STAGE_THREE) {

            changeStage(

                    STAGE_GODDESS_CHURCH,

                    "여신의 교회 스테이지 시작!"

            );

        }

    }

    private void changeStage(int nextStage, String startMessage) {
        if (stageTransition.active() || rewardOpen) return;
        for (StageReward reward : runRewards) if (reward.stage() == currentStage) {
            beginStageTransition(nextStage, startMessage); return;
        }
        rewardOpen = true; rewardSelection = 0;
        rewardDestination = nextStage; rewardStageMessage = startMessage;
        player.clearActionInput();
    }

    private int rewardHealthBonus() {
        int bonus = 0;
        for (StageReward reward : runRewards) if (reward.kind() == StageReward.Kind.FORTIFY) bonus += GameBalance.CLEAR_HEALTH;
        return bonus;
    }

    private void updateRewardInput() {
        updateMusicInput();
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) { pauseGame(); return; }
        for (int i = 0; i < 3; i++) if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) rewardSelection = i;
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || KeyBindings.justPressed(KeyBindings.Action.LEFT)) rewardSelection = (rewardSelection + 2) % 3;
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || KeyBindings.justPressed(KeyBindings.Action.RIGHT)) rewardSelection = (rewardSelection + 1) % 3;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) { confirmReward(); return; }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;
        for (int i = 0; i < 3; i++) if (isMouseInside(RewardView.cardBounds(screenLeft(), i))) { rewardSelection = i; return; }
        if (isMouseInside(RewardView.continueBounds(screenLeft()))) confirmReward();
    }

    private void confirmReward() {
        if (!rewardOpen || gameMode != GameMode.PLAYING || !player.isAlive()) return;
        playAudio(GameAudio.Cue.UI_CONFIRM);
        StageReward.Kind kind = StageReward.Kind.values()[rewardSelection];
        String detail;
        if (kind == StageReward.Kind.REST) {
            if (player.getHealth() == player.getMaxHealth()) { healPotions++; detail = "+1 회복 포션"; }
            else {
                int before = player.getHealth(); player.heal(player.getMaxHealth());
                detail = "체력 " + before + "/" + player.getMaxHealth() + " -> " + player.getHealth() + "/" + player.getMaxHealth();
            }
        } else if (kind == StageReward.Kind.GOLD) {
            awardGold(GameBalance.CLEAR_GOLD);
            detail = "+" + GameBalance.CLEAR_GOLD + " 골드";
        } else { player.fortifyFromReward(); detail = "+" + GameBalance.CLEAR_HEALTH + " 최대 체력"; }
        runRewards.add(new StageReward(currentStage, kind, detail)); runStats.clearRegion();
        rewardOpen = false; player.clearActionInput();
        beginStageTransition(rewardDestination, rewardStageMessage);
        rewardDestination = 0; rewardStageMessage = null;
    }

    private void beginStageTransition(int nextStage, String startMessage) {
        pendingStage = nextStage;
        pendingStageMessage = startMessage;
        stageTransition.begin(nextStage, true);
    }

    private void advanceStageTransition(float delta) {
        if (stageTransition.update(delta) && pendingStage != 0) {
            enterStage(pendingStage, pendingStageMessage);
            pendingStage = 0;
            pendingStageMessage = null;
        }
    }

    private void enterStage(int nextStage, String startMessage) {
        if (currentStage == STAGE_TUTORIAL) { startStage(nextStage); return; }
        savedHealth = player.getHealth(); savedBuffTime = player.getAttackPotionTimer();savedHasteTime=player.getHastePotionTimer();
        disposeGameObjects(); currentStage = nextStage;
        runStats.enterStage(nextStage);
        selectStageTextures(); createPlatforms(); createGameObjects();
        camera.position.set(VIEW_WIDTH / 2, WORLD_HEIGHT / 2, 0); camera.update();
        tutorial.bind(player, TutorialGuide.LESSON_COUNT);
        if (currentStage != STAGE_TUTORIAL) captureCheckpoint();
        System.out.println(startMessage);
    }

    private void updateMusicInput() {

        if (!KeyBindings.justPressed(KeyBindings.Action.MUTE)) {

            return;

        }

        musicMuted = !musicMuted;

        if (!musicMuted && musicVolume == 0) musicVolume = .25f;
        applyMusicVolume();
        saveSettings();

        System.out.println(

                musicMuted

                        ? "배경 음악 음소거"

                        : "배경 음악 재생"

        );

    }

    private void restartGame() {

        startStage(STAGE_TUTORIAL);

    }

    private void startStage(int stage) {
        exploration.reset();
        resetRunData(); disposeGameObjects();
        currentStage = stage;
        if(stage>STAGE_ONE){
            ProgressionBalance.Reference reference=ProgressionBalance.reference(stage);
            attackLevels=reference.attackLevels();healthLevels=reference.healthLevels();savedHealth=reference.health();
        }
        selectStageTextures(); createPlatforms(); createGameObjects();
        camera.position.set(VIEW_WIDTH / 2, WORLD_HEIGHT / 2, 0); camera.update();
        gameMode = GameMode.PLAYING;
        menuPage = MenuPage.MAIN;
        runStats.reset(Math.max(1, stage));
        tutorial.bind(player, stage == STAGE_TUTORIAL ? 0 : TutorialGuide.LESSON_COUNT);
        if (stage == STAGE_TUTORIAL) tutorial.requireTarget();
        if (currentStage != STAGE_TUTORIAL) captureCheckpoint();
        if (stage != STAGE_TUTORIAL) stageTransition.begin(stage, false);
    }

    private void resetRunData() {
        goldDrops.clear();trainingRespawn=0;
        rewardOpen = false; rewardSelection = rewardDestination = resultPage = 0; rewardStageMessage = null;
        runRewards.clear();
        runDefeated = 0;
        runGoldEarned = 0;
        stageTransition.reset();
        pendingPauseAction = 0;
        pauseSelection = pauseReturnSelection = 0;
        pendingStage = 0;
        pendingStageMessage = null;
        feedback.reset(1f);

        gold = 0;

        attackLevels = 0;

        healthLevels = 0;

        healPotions = 0;

        attackPotions = 0;speedPotions=0;savedHasteTime=0;

        savedHealth = GameBalance.BASE_HEALTH;

        savedBuffTime = 0f;

        shopOpen = false;

        inventoryOpen = false;
        inventoryMessage = "";
        inventoryMessageTimer = 0;

        shopMessage = "";

        shopMessageTimer = 0f;

        tutorial.skip();
        runStats.reset(1);
        checkpoint = retryCheckpoint = null;
        retryStats = null;
        retryTutorialStep = TutorialGuide.LESSON_COUNT;

    }

    private void finishRun(GameMode result) {
        if (gameMode != GameMode.PLAYING) return;
        boolean cleared = result == GameMode.CLEARED;
        if(gameAudio!=null){if(cleared)gameAudio.victory();else playAudio(GameAudio.Cue.PLAYER_DOWN);}
        if (cleared) runStats.clearRegion();
        StageCheckpoint savedCheckpoint = checkpoint;
        RunStats savedStats = runStats.copy();
        int lesson = tutorial.step();
        boolean best = cleared && clearRecords.saveClear(runStats.startStage, runStats.seconds, runStats.damageTaken);
        ClearRecords.Summary record = clearRecords.read(runStats.startStage);
        lastResult = new RunResult(cleared, currentStage, runDefeated + (cleared ? 1 : 0), runGoldEarned, gold,
                runStats.seconds, runStats.damageTaken, runStats.potionsUsed, runStats.retries,
                runStats.startStage, best, record.bestSeconds(), record.clears(),
                runStats.snapshot(currentStage), runRewards, attackLevels, healthLevels, rewardHealthBonus(),
                runStats.attacks, runStats.skills, runStats.dashes);
        resetRunData();
        if (!cleared) { retryCheckpoint = savedCheckpoint; retryStats = savedStats; retryTutorialStep = lesson; }
        gameMode = result;
        if (cleared && !DEBUG_STAGE_SKIP && online.completed(lastResult)) {
            onlineFromResult = true;
            onlineScreen.openEntry(online);
            menuPage = MenuPage.ONLINE;
            gameMode = GameMode.MENU;
        }
    }

    private void captureCheckpoint() {
        checkpoint = new StageCheckpoint(currentStage, gold, attackLevels, healthLevels,
                healPotions, attackPotions, player.getHealth(), player.getAttackPotionTimer(), runDefeated, runGoldEarned, runRewards,speedPotions,player.getHastePotionTimer());
    }

    private void retryStage() {
        if (retryCheckpoint == null) { startStage(lastResult == null ? STAGE_ONE : lastResult.stage()); return; }
        StageCheckpoint entry = retryCheckpoint;
        RunStats accumulated = retryStats.copy();
        int lesson = retryTutorialStep;
        resetRunData();
        disposeGameObjects();
        runStats = accumulated; runStats.retry();
        currentStage = entry.stage(); gold = entry.gold();
        attackLevels = entry.attackLevels(); healthLevels = entry.healthLevels();
        healPotions = entry.heals(); attackPotions = entry.powers();speedPotions=entry.speeds();savedHasteTime=entry.hasteSeconds();
        savedHealth = entry.health(); savedBuffTime = entry.buffSeconds();
        runDefeated = entry.defeated(); runGoldEarned = entry.earned();
        runRewards.addAll(entry.rewards());
        selectStageTextures(); createPlatforms(); createGameObjects();
        checkpoint = entry;
        tutorial.bind(player, currentStage == STAGE_ONE ? lesson : TutorialGuide.LESSON_COUNT);
        camera.position.set(VIEW_WIDTH / 2, WORLD_HEIGHT / 2, 0); camera.update();
        gameMode = GameMode.PLAYING; menuPage = MenuPage.MAIN;
        stageTransition.begin(currentStage, false);
    }

    private void returnToMainMenu() {

        resetRunData();

        gameMode = GameMode.MENU;

        menuPage = MenuPage.MAIN;

        camera.position.set(VIEW_WIDTH / 2f, WORLD_HEIGHT / 2f, 0f);

        camera.update();

    }

    private void disposeGameObjects() {
        if(gameAudio!=null)gameAudio.resetWorld(null);
        goldDrops.clear();
        if(lamplighter!=null){lamplighter.close();lamplighter=null;}
        if(sideBoss!=null){sideBoss.close();sideBoss=null;}

        if (player != null) {

            player.dispose();

            player = null;

        }

        for (Enemy enemy : enemies) {

            enemy.dispose();

        }

        enemies.clear();

        if (fallenGod != null) {

            fallenGod.dispose();

            fallenGod = null;

        }

    }

    private void updateCamera() {
        float dt=Math.min(Gdx.graphics.getDeltaTime(),.05f),blend=options.on(GameSettings.Option.SMOOTH_CAMERA)?1-(float)Math.exp(-13*dt):1;
        float targetX=MathUtils.clamp(player.getCenterX()+(player.isFacingRight()?60:-60)+feedback.cameraKickX(),VIEW_WIDTH/2,getCurrentWorldWidth()-VIEW_WIDTH/2);
        camera.position.x=MathUtils.lerp(camera.position.x,targetX,blend);
        boolean canLook = gameMode == GameMode.PLAYING && player.isAlive()
                && !viewingMap && !shopOpen && !inventoryOpen && !rewardOpen && !stageTransition.active();
        float lookOffset = cameraLook.update(dt, player.isLookingUp(), player.isLookingDown(), canLook, player.isLookingDown());
        float normalMinY=StageLayout.bottom(currentStage)+VIEW_HEIGHT/2,maxY=StageLayout.top(currentStage)-VIEW_HEIGHT/2;
        float minY=normalMinY+Math.min(0,lookOffset);
        // Let the camera finish easing back instead of snapping up with the returning boundary.
        if(camera.position.y<normalMinY)minY=Math.min(minY,camera.position.y);
        float neutralY=player.getY()+100+MathUtils.clamp(player.getVelocityY()*.06f,-30,40);
        float targetY=MathUtils.clamp(neutralY,normalMinY,maxY)+lookOffset;
        targetY=MathUtils.clamp(targetY,minY,maxY);
        camera.position.y=MathUtils.lerp(camera.position.y,targetY,blend);
        if(player.isGrounded())camera.position.y=Math.min(camera.position.y,Math.max(player.getY()+106,normalMinY)+Math.max(0,lookOffset));
        // Keep the entire looking pose in view, including during smooth return/falling.
        camera.position.y=MathUtils.clamp(camera.position.y,player.getY()-48,player.getY()+172);
        camera.position.x=MathUtils.clamp(camera.position.x,VIEW_WIDTH/2,getCurrentWorldWidth()-VIEW_WIDTH/2);
        camera.position.y=MathUtils.clamp(camera.position.y,minY,maxY);
        if(lookOffset==0&&Math.abs(camera.position.y-normalMinY)<.01f)camera.position.y=normalMinY;
        // Alpha bounds include the tilted hood, prone legs and sword, not just the body collider.
        // A few pixels of edge overscan are preferable to cutting off the actual artwork.
        Rectangle visible=player.getVisualBounds();
        camera.position.x=MathUtils.clamp(camera.position.x,visible.x+visible.width-VIEW_WIDTH/2+8,visible.x+VIEW_WIDTH/2-8);
        camera.position.y=MathUtils.clamp(camera.position.y,visible.y+visible.height-VIEW_HEIGHT/2+8,visible.y+VIEW_HEIGHT/2-8);
        camera.update();
    }

    private float getCurrentWorldWidth() {
        if (currentStage == STAGE_TUTORIAL) return TUTORIAL_WORLD_WIDTH;

        if (currentStage ==

                STAGE_GODDESS_CHURCH) {

            return GODDESS_CHURCH_WORLD_WIDTH;

        }

        if (currentStage == STAGE_TWO) {

            return STAGE_TWO_WORLD_WIDTH;

        }

        if (currentStage == STAGE_THREE) {

            return STAGE_THREE_WORLD_WIDTH;

        }

        return STAGE_ONE_WORLD_WIDTH;

    }

    private void checkPlayerAttack() {
        if (lastAttackSequence != player.getAttackCount()) {
            lastAttackSequence = player.getAttackCount(); enemiesHitThisAttack.clear(); bossHitThisAttack = false;
            lamplighterHitThisAttack=false;
            sideBossHitThisAttack=false;
        }

        if (!player.isAttacking()) {

            enemiesHitThisAttack.clear();

            bossHitThisAttack = false;
            lamplighterHitThisAttack=false;
            sideBossHitThisAttack=false;

            return;

        }

        if (!player.isAttackActive()) return;

        Rectangle attackBounds =

                player.getAttackBounds();
        if(lamplighter!=null&&!lamplighterHitThisAttack){
            int dealt=lamplighter.hit(attackBounds,player.getCurrentAttackDamage());
            if(dealt>0){lamplighterHitThisAttack=true;lamplighterImpact(dealt,player.isComboFinisher());}
        }
        if(sideBoss!=null&&!sideBossHitThisAttack){
            int dealt=sideBoss.hit(attackBounds,player.getCurrentAttackDamage());
            if(dealt>0){sideBossHitThisAttack=true;sideBossImpact(dealt,player.isComboFinisher());}
        }

        for (Enemy enemy : enemies) {

            if (!enemy.isAlive() ||

                    enemiesHitThisAttack.contains(enemy)) {

                continue;

            }

            if (attackBounds.overlaps(

                    enemy.getBounds()

            )) {

                int healthBeforeHit = enemy.getHealth();
                enemy.takeDamage(

                        player.getCurrentAttackDamage(),

                        player.getCenterX(),player.isComboFinisher()

                );

                int dealt = healthBeforeHit - enemy.getHealth();
                Rectangle enemyBounds = enemy.getBounds();
                swordImpact(enemyBounds,enemy==trainingTarget&&dealt>0?enemy.getLastHitDamage():dealt,player.isComboFinisher(),enemyBounds.y+enemyBounds.height+14);
                enemiesHitThisAttack.add(enemy);

            }

        }

        if (fallenGod != null &&

                fallenGod.isAlive() &&

                !bossHitThisAttack &&

                attackBounds.overlaps(

                        fallenGod.getBounds()

                )) {

            int healthBeforeHit = fallenGod.getHealth();
            fallenGod.takeDamage(player.getCurrentAttackDamage());
            int dealt = healthBeforeHit - fallenGod.getHealth();
            Rectangle bossBounds = fallenGod.getBounds();
            swordImpact(bossBounds,dealt,player.isComboFinisher(),Math.min(200,bossBounds.y+bossBounds.height+14));

            bossHitThisAttack = true;

        }

    }

    private void checkSkillAttack() {
        if (lastSkillSequence != player.getSkillCount()) {
            lastSkillSequence = player.getSkillCount(); enemiesHitThisSkill.clear(); bossHitThisSkill = false;
            lamplighterHitThisSkill=false;
            sideBossHitThisSkill=false;
        }
        if (!player.isUsingSkill()) { enemiesHitThisSkill.clear(); bossHitThisSkill = false; lamplighterHitThisSkill=sideBossHitThisSkill=false;return; }
        if (!player.isSkillActive()) return;
        Rectangle bounds = player.getSkillBounds();
        if(lamplighter!=null&&!lamplighterHitThisSkill){
            float center=lamplighter.boss.cx();
            if(player.isFacingRight()?center>=player.getSkillSweepStartX():center<=player.getSkillSweepStartX()){
                int dealt=lamplighter.hit(bounds,player.getCurrentSkillDamage());
                if(dealt>0){lamplighterHitThisSkill=true;lamplighterImpact(dealt);}
            }
        }
        if(sideBoss!=null&&!sideBossHitThisSkill){
            float center=sideBoss.boss.cx();
            if(player.isFacingRight()?center>=player.getSkillSweepStartX():center<=player.getSkillSweepStartX()){
                int dealt=sideBoss.hit(bounds,player.getCurrentSkillDamage());
                if(dealt>0){sideBossHitThisSkill=true;sideBossImpact(dealt);}
            }
        }
        for (Enemy enemy : enemies) {
            if (enemy.getHealth() <= 0 || enemiesHitThisSkill.contains(enemy) || !bounds.overlaps(enemy.getBounds())) continue;
            float targetCenter = enemy.getBounds().x + enemy.getBounds().width / 2;
            if (player.isFacingRight() ? targetCenter < player.getSkillSweepStartX() : targetCenter > player.getSkillSweepStartX()) continue;
            int before=enemy.getHealth();enemy.takeDamage(player.getCurrentSkillDamage(), player.getCenterX(), true);
            int dealt=before-enemy.getHealth();
            if(dealt>0){
                Rectangle target=enemy.getBounds();
                feedback.hit(enemy.getCenterX(),target.y+target.height*.6f,enemy==trainingTarget?enemy.getLastHitDamage():dealt,false,true,target.y+target.height+14);feedback.critical(player.isSkillCritical());
                audioHit(true,player.isSkillCritical(),true);
            }
            enemiesHitThisSkill.add(enemy);
        }
        if (fallenGod != null && fallenGod.isAlive() && !bossHitThisSkill && bounds.overlaps(fallenGod.getBounds())
                && (player.isFacingRight() ? fallenGod.getBounds().x + fallenGod.getBounds().width/2 >= player.getSkillSweepStartX()
                        : fallenGod.getBounds().x + fallenGod.getBounds().width/2 <= player.getSkillSweepStartX())) {
            int before=fallenGod.getHealth();fallenGod.takeDamage(player.getCurrentSkillDamage());
            int dealt=before-fallenGod.getHealth();Rectangle r=fallenGod.getBounds();
            feedback.hit(r.x+r.width/2,r.y+r.height*.6f,dealt,false,true,r.y+r.height+14);if(dealt>0){feedback.critical(player.isSkillCritical());audioHit(true,player.isSkillCritical(),true);}
            bossHitThisSkill = true;
        }
    }

    private void lamplighterImpact(int dealt){
        lamplighterImpact(dealt,false,false);
    }
    private void lamplighterImpact(int dealt,boolean heavy){
        lamplighterImpact(dealt,heavy,true);
    }
    private void lamplighterImpact(int dealt,boolean heavy,boolean sword){
        Rectangle r=lamplighter.boss.body;
        if(sword)swordImpact(r,dealt,heavy,r.y+r.height+14);
        else {feedback.hit(r.x+r.width/2,r.y+65,dealt,false,heavy,r.y+r.height+14);if(dealt>0)feedback.critical(player.isSkillCritical());}
        if(!sword&&dealt>0)audioHit(true,player.isSkillCritical(),heavy);
    }

    private void sideBossImpact(int dealt){
        sideBossImpact(dealt,false,false);
    }
    private void sideBossImpact(int dealt,boolean heavy){
        sideBossImpact(dealt,heavy,true);
    }
    private void sideBossImpact(int dealt,boolean heavy,boolean sword){
        Rectangle r=sideBoss.boss.body;
        if(sword)swordImpact(r,dealt,heavy,r.y+r.height+14);
        else {feedback.hit(r.x+r.width/2,r.y+65,dealt,false,heavy,r.y+r.height+14);if(dealt>0)feedback.critical(player.isSkillCritical());}
        if(!sword&&dealt>0)audioHit(true,player.isSkillCritical(),heavy);
    }
    private void swordImpact(Rectangle target,int dealt,boolean heavy,float labelY){
        if(dealt>0)audioHit(false,player.isAttackCritical(),heavy);
        Rectangle blade=player.getAttackBounds();
        float x=(Math.max(blade.x,target.x)+Math.min(blade.x+blade.width,target.x+target.width))*.5f;
        float y=(Math.max(blade.y,target.y)+Math.min(blade.y+blade.height,target.y+target.height))*.5f;
        feedback.swordHit(x,y,dealt,heavy,labelY);if(dealt>0)feedback.critical(player.isAttackCritical());
    }

    private void drawGame() {

        viewport.apply();

        ScreenUtils.clear(

                0.03f,

                0.03f,

                0.06f,

                1f

        );

        spriteBatch.setProjectionMatrix(

                camera.combined

        );

        shapeRenderer.setProjectionMatrix(

                camera.combined

        );

        spriteBatch.begin();

        spriteBatch.normal();
        spriteBatch.worldBrightness(options.value(GameSettings.Option.BRIGHTNESS)/100f);
        drawBackground();
        drawMoonAtmosphere();
        spriteBatch.normal();

        stageScenery.draw(spriteBatch,uiTheme,currentStage,camera.position.x,moonTime,worldProps,terrainTiles.get(stage2GroundTileTexture));
        drawGroundTiles();

        drawPlatformTiles();

        gimmicks.draw(spriteBatch,uiTheme,terrainTiles.get(stage2GroundTileTexture),worldProps);
        if(lamplighter!=null)lamplighter.drawRoom(spriteBatch,uiTheme,uiFont,player,terrainTiles.get(stage2GroundTileTexture));
        if(sideBoss!=null)sideBoss.drawRoom(spriteBatch,uiTheme,uiFont,player,terrainTiles.get(groundTileTexture));
        drawMerchant();
        regionGuide.drawSupplies(spriteBatch,uiTheme,worldProps,player,moonTime);
        if (currentStage != STAGE_TUTORIAL && currentStage != STAGE_GODDESS_CHURCH)
            journeyView.exit(spriteBatch, uiFont, getCurrentWorldWidth() - 100, GROUND_Y, remainingGuardians());

        spriteBatch.silhouette(false);
        for (Enemy enemy : enemies) {

            spriteBatch.enemySilhouette(enemy.isGuardian());
            enemy.draw(spriteBatch);

        }

        spriteBatch.silhouette(false);
        if (fallenGod != null) {
            spriteBatch.normal();
            fallenGod.draw(spriteBatch);

        }

        spriteBatch.silhouette(true);
        if(lamplighter!=null){spriteBatch.normal();lamplighter.drawActor(spriteBatch,player);spriteBatch.silhouette(true);}
        if(sideBoss!=null){spriteBatch.normal();sideBoss.drawActor(spriteBatch,player);spriteBatch.silhouette(true);}
        spriteBatch.normal();PotionAura.drawBehind(spriteBatch,uiTheme,player,moonTime);
        ChargeFocus.drawBehind(spriteBatch,uiTheme,player,moonTime);spriteBatch.playerSilhouette(player);
        player.draw(spriteBatch);
        spriteBatch.normal();
        for(Enemy enemy:enemies)enemy.drawProjectiles(spriteBatch);
        if(lamplighter!=null)lamplighter.drawEffects(spriteBatch);
        if(sideBoss!=null)sideBoss.drawEffects(spriteBatch);
        if(fallenGod!=null)fallenGod.drawEffects(spriteBatch);
        PotionAura.drawFront(spriteBatch,uiTheme,player,moonTime);
        ChargeFocus.drawFront(spriteBatch,uiTheme,player,moonTime);
        player.drawAttackEffects(spriteBatch);
        goldDrops.draw(spriteBatch,uiTheme);

        spriteBatch.end();

        shapeRenderer.begin(

                ShapeRenderer.ShapeType.Filled

        );

        drawEnemyHealthBars();

        if (DEBUG_ATTACK_BOUNDS) drawAttackBounds();

        feedback.drawSparks(shapeRenderer);
        shapeRenderer.end();
        enemyAttackView.draw(shapeRenderer, enemies, fallenGod);

        spriteBatch.begin();

        gimmicks.drawLabels(spriteBatch, uiTheme, uiFont, player);
        if(currentStage==STAGE_TUTORIAL)journeyView.tutorialWorld(spriteBatch,uiFont,tutorial);
        enemyAttackView.labels(spriteBatch, uiFont, uiTheme, enemies, fallenGod);
        feedback.drawText(spriteBatch, uiFont, uiTheme);
        PotionAura.drawUseCue(spriteBatch,uiTheme,uiFont,player,healPotionIcon,attackPotionIcon,speedPotionIcon);
        ChargeFocus.drawLabel(spriteBatch,uiTheme,uiFont,player);
        spriteBatch.end();
        uiViewport.apply();
        spriteBatch.setProjectionMatrix(uiCamera.combined);
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        spriteBatch.begin();
        if (!shopOpen && !inventoryOpen && !rewardOpen && !stageTransition.active()) drawHud();

        if (shopOpen) drawShop();

        if (inventoryOpen) drawInventory();
        if (rewardOpen) drawReward();
        stageTransition.draw(spriteBatch, uiFont, screenLeft());

        spriteBatch.end();
        if (showScreenControls && !viewingMap && gameMode == GameMode.PLAYING && !shopOpen && !inventoryOpen && !rewardOpen && !stageTransition.active()) {
            gameControls.effects(feedback);gameControls.draw(player, spriteBatch, shapeRenderer, uiFont, uiTheme);
            spriteBatch.setProjectionMatrix(uiCamera.combined);
            shapeRenderer.setProjectionMatrix(uiCamera.combined);
        }

    }

    private void drawBackground() {
        float left=camera.position.x-VIEW_WIDTH/2,bottom=camera.position.y-VIEW_HEIGHT/2;
        float px=MathUtils.clamp(left/Math.max(1,getCurrentWorldWidth()-VIEW_WIDTH),0,1);
        float py=MathUtils.clamp((bottom-StageLayout.bottom(currentStage))/Math.max(1,StageLayout.top(currentStage)-StageLayout.bottom(currentStage)-VIEW_HEIGHT),0,1);
        float w=VIEW_WIDTH*1.4f,h=VIEW_HEIGHT*1.5f;
        spriteBatch.draw(backgroundTexture,left-(w-VIEW_WIDTH)*px,bottom-(h-VIEW_HEIGHT)*py,w,h);
    }

    private void drawMoonAtmosphere() {
        float left=camera.position.x-VIEW_WIDTH/2f,bottom=camera.position.y-VIEW_HEIGHT/2f;
        for(int i=0;i<28;i++){
            float x=left+((i*137.3f+moonTime*(2+i%3))%VIEW_WIDTH);
            float y=bottom+72+(i*61.7f)%240+(float)Math.sin(moonTime*.5f+i)*7;
            uiTheme.rect(spriteBatch,x,y,i%5==0?1.1f:.55f,i%5==0?1.1f:.55f,UiTheme.TEXT,.14f+.10f*(float)Math.sin(i+moonTime));
        }
        for(int i=0;i<12;i++){
            float alpha=(1-i/12f)*.16f;
            uiTheme.rect(spriteBatch,left+i*3,bottom,3,VIEW_HEIGHT,com.badlogic.gdx.graphics.Color.BLACK,alpha);
            uiTheme.rect(spriteBatch,left+VIEW_WIDTH-(i+1)*3,bottom,3,VIEW_HEIGHT,com.badlogic.gdx.graphics.Color.BLACK,alpha);
        }
    }

    private void drawGroundTiles() {
        if(groundArt==null)groundArt=new GroundArt();
        TerrainTile tile=terrainTiles.get(groundTileTexture);
        float left=camera.position.x-VIEW_WIDTH/2-64,right=left+VIEW_WIDTH+128;
        var floors=StageLayout.floors(currentStage);
        float lowest=Float.MAX_VALUE;
        for(Rectangle floor:floors)lowest=Math.min(lowest,floor.y+floor.height);
        for(Rectangle floor:floors){
            float top=floor.y+floor.height;
            float bottom=Math.abs(top-lowest)<.01f?StageLayout.bottom(currentStage)-CameraLook.DOWN_DISTANCE-64:floor.y;
            if(top<camera.position.y-VIEW_HEIGHT/2||bottom>camera.position.y+VIEW_HEIGHT/2)continue;
            groundArt.draw(spriteBatch,tile,floor,bottom,left,right,currentStage,uiTheme);
        }
    }

    private void drawPlatformTiles() {
        TerrainTile tile = terrainTiles.get(platformTileTexture);
        for (Rectangle platform : platforms) {
            boolean fragile=false;for(WorldGimmicks.Bridge bridge:gimmicks.bridges)if(bridge.bounds==platform){fragile=true;break;}
            if(fragile)continue;
            float top = platform.y + platform.height;
            float endX = platform.x + platform.width;
            for (float tileX = platform.x; tileX < endX; tileX += PLATFORM_TILE_WIDTH) {
                tile.drawSpan(spriteBatch, tileX, top, PLATFORM_TILE_WIDTH,Math.min(PLATFORM_TILE_WIDTH, endX - tileX), PLATFORM_TILE_HEIGHT);
            }
        }
        spriteBatch.normal();
    }

    private void drawEnemyHealthBars() {

        for (Enemy enemy : enemies) {

            int mode=options.value(GameSettings.Option.ENEMY_BARS);
            if(mode==1||mode==0&&(enemy.getHealth()<enemy.getMaxHealth()||enemy.isGuardian()||enemy.isBraced())) enemy.drawHealthBar(

                    shapeRenderer

            );

        }

    }

    private void drawAttackBounds() {

        if (player.isAttacking()) {

            Rectangle attackBounds =

                    player.getAttackBounds();

            shapeRenderer.setColor(

                    1f,

                    0.8f,

                    0.1f,

                    0.45f

            );

            shapeRenderer.rect(

                    attackBounds.x,

                    attackBounds.y,

                    attackBounds.width,

                    attackBounds.height

            );

        }

        if (fallenGod != null &&

                fallenGod.isAttacking()) {

            Rectangle attackBounds =

                    fallenGod.getAttackBounds();

            shapeRenderer.setColor(

                    0.9f,

                    0.05f,

                    0.1f,

                    0.25f

            );

            shapeRenderer.rect(

                    attackBounds.x,

                    attackBounds.y,

                    attackBounds.width,

                    attackBounds.height

            );

        }

    }

    private float screenLeft() {

        return 0f;

    }

    private float tutorialPanelLeft(){return screenLeft();}
    private float tutorialPanelOffsetY(){return 0;}

    private float merchantX() {

        return getCurrentWorldWidth() - 250f;

    }

    private boolean isNearMerchant() {

        return currentStage != STAGE_TUTORIAL && currentStage != STAGE_GODDESS_CHURCH && player != null &&

                player.isAlive() &&

                Math.abs(player.getCenterX() - (merchantX() + GameBalance.character(48f))) <= 115f &&

                Math.abs(player.getY() - GROUND_Y) <= 70f;

    }

    private Rectangle merchantIconBounds() {

        return new Rectangle(merchantX() + GameBalance.character(48f) - 19f,
                GROUND_Y + GameBalance.character(121f), 38f, 38f);

    }

    private boolean isMouseInside(Rectangle bounds) {

        Vector2 cursor = uiViewport.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));

        return bounds.contains(cursor);

    }

    private boolean isMouseInsideWorld(Rectangle bounds) {
        Vector2 cursor = viewport.unproject(new Vector2(Gdx.input.getX(), Gdx.input.getY()));
        return bounds.contains(cursor);
    }
    private void drawMerchant() {

        if (currentStage == STAGE_TUTORIAL || currentStage == STAGE_GODDESS_CHURCH) return;

        int frame = (int) (merchantAnimationTime / .32f) % 4;
        moonRelics.draw(spriteBatch, frame, 0, merchantX() + GameBalance.character(48),
                GROUND_Y, GameBalance.character(106), true);

        if (isNearMerchant()) {

            Rectangle prompt = merchantIconBounds();

            if (merchantInteractIcon != null) {

                spriteBatch.draw(merchantInteractIcon, prompt.x, prompt.y,

                        prompt.width, prompt.height);

            }

            Rectangle keyLabel = new Rectangle(prompt.x + prompt.width / 2 - 62, prompt.y + prompt.height + 4, 124, 21);
            uiTheme.panel(spriteBatch, keyLabel.x, keyLabel.y, keyLabel.width, keyLabel.height);
            uiTheme.centered(spriteBatch, uiFont, "[" + KeyBindings.name(KeyBindings.Action.INTERACT) + "] 상점",
                    keyLabel, .7f, UiTheme.TEXT);

        }

    }

    private void showShopMessage(String message) {

        shopMessage = message;

        shopMessageTimer = 1.4f;

    }

    private Rectangle closeBounds() {

        return ShopView.closeBounds(screenLeft());

    }

    private Rectangle buyBounds(int row) {

        return ShopView.buyBounds(screenLeft(), row);

    }

    private void updateShopInput(float deltaTime) {

        if (shopMessageTimer > 0f) shopMessageTimer -= deltaTime;

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {

            shopOpen = false;
            player.clearActionInput();

            return;

        }

        if(shopPointerX!=Gdx.input.getX()||shopPointerY!=Gdx.input.getY()){
            shopPointerX=Gdx.input.getX();shopPointerY=Gdx.input.getY();
            for(int row=0;row<5;row++)if(isMouseInside(buyBounds(row)))shopSelection=row;
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.UP)||Gdx.input.isKeyJustPressed(Input.Keys.W))shopSelection=Math.floorMod(shopSelection-1,5);
        if(Gdx.input.isKeyJustPressed(Input.Keys.DOWN)||Gdx.input.isKeyJustPressed(Input.Keys.S))shopSelection=(shopSelection+1)%5;
        if(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)||Gdx.input.isKeyJustPressed(Input.Keys.SPACE)){purchase(shopSelection);return;}
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;

        if (isMouseInside(closeBounds())) {

            shopOpen = false;
            player.clearActionInput();

            return;

        }

        for (int row = 0; row < 5; row++) {

            if (isMouseInside(buyBounds(row))) {

                shopSelection=row;purchase(row);

                return;

            }

        }

    }

    private void purchase(int row) {

        int price;

        switch (row) {

            case 0: price = ATTACK_PRICE; break;

            case 1: price = HEALTH_PRICE; break;

            case 2: price = HEAL_POTION_PRICE; break;

            case 3: price = ATTACK_POTION_PRICE; break;
            case 4: price = ATTACK_POTION_PRICE; break;

            default: return;

        }

        if (gold < price) {
            playAudio(GameAudio.Cue.DENY);

            shopMessageSuccess = false;
            shopLastPurchase = -1;
            showShopMessage("부족한 골드: " + (price - gold) + "");

            return;

        }

        gold -= price;

        switch (row) {

            case 0:

                attackLevels++;

                player.upgradeAttack();

                break;

            case 1:

                healthLevels++;

                player.upgradeMaxHealth();

                break;

            case 2:

                healPotions++;

                break;

            case 3:

                attackPotions++;

                break;

            case 4: speedPotions++;break;
            default: break;

        }

        shopMessageSuccess = true;
        playAudio(GameAudio.Cue.PURCHASE);
        shopLastPurchase = row;
        showShopMessage(new String[]{"공격력을 강화했습니다.", "체력을 강화했습니다.",
                "회복 포션을 구매했습니다.", "공격력 포션을 구매했습니다.","신속 포션을 구매했습니다."}[row]);

    }

    private void useHealPotion() {
        if (healPotions <= 0) {
            showInventoryMessage("회복 포션이 없습니다. 상점에서 구매하세요.", false);
            return;
        }
        int before = player.getHealth();
        if (player.heal(GameBalance.healing(player.getMaxHealth()))) {
            healPotions--;
            feedback.action(KeyBindings.Action.HEAL);player.showHealingAura();
            playAudio(GameAudio.Cue.HEAL);
            runStats.potion();
            showInventoryMessage("회복량: " + (player.getHealth() - before) + " 체력", true);
        } else showInventoryMessage("체력이 가득 차 있습니다. 포션은 소비되지 않았습니다.", false);
    }

    private void showInventoryMessage(String message, boolean success) {
        if(!success)playAudio(GameAudio.Cue.DENY);
        inventoryMessage = message;
        inventoryMessageSuccess = success;
        inventoryMessageTimer = 3f;
    }

    private void useHastePotion(){
        if(speedPotions<=0){showInventoryMessage("신속 포션이 없습니다.",false);return;}
        if(!player.isAlive())return;
        speedPotions--;runStats.potion();player.drinkHastePotion();feedback.action(KeyBindings.Action.HASTE);
        playAudio(GameAudio.Cue.HASTE);
        showInventoryMessage("이동속도 +50% / "+(int)GameBalance.HASTE_DURATION+"초",true);
    }
    private void useAttackPotion() {
        if (attackPotions <= 0) {
            showInventoryMessage("공격력 포션이 없습니다. 상점에서 구매하세요.", false);
        } else if (player.isAlive()) {
            attackPotions--;
            runStats.potion();
            player.drinkAttackPotion();
            feedback.action(KeyBindings.Action.POWER);
            playAudio(GameAudio.Cue.POWER);
            showInventoryMessage("공격력 +100% / 지속 시간 "
                    + (int)GameBalance.POWER_DURATION + "초", true);
        }
    }

    private Rectangle inventoryUseBounds(int row) {
        return InventoryView.useBounds(screenLeft(), row);
    }

    private void updateInventoryInput() {
        if (KeyBindings.justPressed(KeyBindings.Action.INVENTORY) || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            inventoryOpen = false;
            if (currentStage == STAGE_TUTORIAL) tutorial.inventoryClosed();
            player.clearActionInput();
            return;
        }
        if (KeyBindings.justPressed(KeyBindings.Action.HEAL)) useHealPotion();
        if (KeyBindings.justPressed(KeyBindings.Action.POWER)) useAttackPotion();
        if (KeyBindings.justPressed(KeyBindings.Action.HASTE)) useHastePotion();
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;
        if (isMouseInside(InventoryView.closeBounds(screenLeft()))) {
            inventoryOpen = false;
            if (currentStage == STAGE_TUTORIAL) tutorial.inventoryClosed();
            player.clearActionInput();
        } else if (isMouseInside(inventoryUseBounds(0))) useHealPotion();
        else if (isMouseInside(inventoryUseBounds(1))) useAttackPotion();
        else if(isMouseInside(inventoryUseBounds(2)))useHastePotion();
    }

    private void drawInventory() {
        int hovered = -1;
        for (int row = 0; row < 3; row++) if (isMouseInside(inventoryUseBounds(row))) hovered = row;
        inventoryView.draw(spriteBatch, uiFont, screenLeft(), player, healPotions, attackPotions,speedPotions,
                healPotionIcon, attackPotionIcon,speedPotionIcon, hovered, Gdx.input.isButtonPressed(Input.Buttons.LEFT),
                isMouseInside(InventoryView.closeBounds(screenLeft())),
                inventoryMessageTimer > 0 ? inventoryMessage : "", inventoryMessageSuccess);
    }

    private void drawHud() {
        gameHud.effects(feedback);
        feedback.drawScreenPulse(spriteBatch, uiTheme, screenLeft());
        int actionHover=-1;
        if(!showScreenControls)for(int i=0;i<3;i++)if(isMouseInside(GameHud.actionBounds(screenLeft(),i)))actionHover=i;
        gameHud.pointer(isMouseInside(GameHud.pauseBounds(screenLeft())),
                isMouseInside(GameHud.inventoryBounds(screenLeft())),Gdx.input.isButtonPressed(Input.Buttons.LEFT),actionHover);
        gameHud.draw(spriteBatch, uiFont, screenLeft(), player, feedback.trailRatio(),
                healPotions, attackPotions,speedPotions, gold, healPotionIcon, attackPotionIcon, goldIcon,speedPotionIcon);
        if(currentStage!=STAGE_TUTORIAL)gameHud.drawTime(spriteBatch,uiFont,screenLeft(),runStats.seconds);
        gameHud.drawBoss(spriteBatch, uiFont, screenLeft(), fallenGod);
        if(lamplighter!=null)lamplighter.drawHud(spriteBatch,uiTheme,uiFont,screenLeft());
        if(sideBoss!=null)sideBoss.drawHud(spriteBatch,uiTheme,uiFont,screenLeft());
        gameHud.drawActions(spriteBatch, uiFont, screenLeft(), player, showScreenControls,
                feedback.showsSkillInterrupted());
        int defeated = 0;
        for (Enemy enemy : enemies) if (enemy.getHealth() <= 0) defeated++;
        boolean sideFight=lamplighter!=null&&lamplighter.boss.active()||sideBoss!=null&&sideBoss.boss.active();
        if(sideFight)uiTheme.centered(spriteBatch,uiFont,StageLayout.name(currentStage),new Rectangle(screenLeft()+219,328,260,22),.78f,UiTheme.TEXT);
        else if (currentStage != STAGE_TUTORIAL) journeyView.progress(spriteBatch, uiFont, screenLeft(), currentStage, defeated, enemies.size(),
                player.getX(), getCurrentWorldWidth(), fallenGod, runStats, remainingGuardians());
        if (!sideFight&&currentStage >= STAGE_ONE && currentStage <= STAGE_THREE) regionGuide.drawHint(spriteBatch, uiFont, uiTheme, screenLeft());
        if(currentStage>=1&&currentStage<=3){
            if(viewingMap||options.on(GameSettings.Option.MINIMAP))exploration.draw(spriteBatch,uiTheme,uiFont,currentStage,player,gimmicks,regionGuide,lamplighter,sideBoss,!viewingMap);
        }
        if(viewingMap)PlayerStatsView.draw(spriteBatch,uiTheme,uiFont,player,PlayerStatsView.mapBounds(),false);
        else if(options.on(GameSettings.Option.PLAYER_STATS)){
            int hover=-1;
            for(int i=0;i<5;i++)if(isMouseInside(PlayerStatsView.hudCell(i)))hover=i;
            PlayerStatsView.draw(spriteBatch,uiTheme,uiFont,player,PlayerStatsView.hudBounds(),true,hover);
        }
        if(options.on(GameSettings.Option.SHOW_FPS))uiTheme.text(spriteBatch,uiFont,Gdx.graphics.getFramesPerSecond()+" FPS",178,26,.6f,UiTheme.MUTED,90);
        if (currentStage == STAGE_TUTORIAL) journeyView.tutorial(spriteBatch, uiFont, tutorialPanelLeft(), tutorial,
                isMouseInside(JourneyView.skipBounds(tutorialPanelLeft(),tutorialPanelOffsetY())), Gdx.input.isButtonPressed(Input.Buttons.LEFT),tutorialPanelOffsetY());
    }

    private void drawReward() {
        int hovered = -1;
        for (int i = 0; i < 3; i++) if (isMouseInside(RewardView.cardBounds(screenLeft(), i))) hovered = i;
        rewardView.draw(spriteBatch, uiFont, screenLeft(), currentStage, player, gold, rewardSelection, hovered,
                isMouseInside(RewardView.continueBounds(screenLeft())), Gdx.input.isButtonPressed(Input.Buttons.LEFT),
                new Texture[]{healPotionIcon, goldIcon, healthUpgradeIcon});
    }

    private void drawShop() {
        int hovered = -1;
        for (int row = 0; row < 5; row++) {
            if (isMouseInside(buyBounds(row))) hovered = row;
        }
        shopView.draw(spriteBatch, uiFont, screenLeft(), goldIcon,
                new Texture[]{attackUpgradeIcon, healthUpgradeIcon, healPotionIcon, attackPotionIcon,speedPotionIcon},
                gold, new int[]{ATTACK_PRICE, HEALTH_PRICE, HEAL_POTION_PRICE, ATTACK_POTION_PRICE,ATTACK_POTION_PRICE},
                new int[]{attackLevels, healthLevels, healPotions, attackPotions,speedPotions}, shopSelection,
                Gdx.input.isButtonPressed(Input.Buttons.LEFT), isMouseInside(closeBounds()),
                shopMessage, shopMessageSuccess, shopLastPurchase, shopMessageTimer,
                player.getAttackDamage(), player.getMaxHealth(), player.getHealth(), player.getAttackPotionTimer() > 0 ? 1 : 0);
    }

    private void updateMenuInput() {
        if (gameMode == GameMode.MENU && menuPage == MenuPage.ONLINE) {
            OnlineScreen.Action action = onlineScreen.update(online, uiViewport);
            if (action == OnlineScreen.Action.PLAY_AGAIN) { onlineFromResult = false; restartGame(); }
            else if (action == OnlineScreen.Action.BACK) {
                if (onlineFromResult) { gameMode = GameMode.CLEARED; onlineFromResult = false; }
                else { menuPage = MenuPage.MAIN; lobbyMouseX = Gdx.input.getX(); lobbyMouseY = Gdx.input.getY(); }
            }
            return;
        }
        if (gameMode == GameMode.MENU && menuPage == MenuPage.CONTROLS) { updateControlsInput(); return; }
        if (gameMode != GameMode.MENU) { updateResultScreenInput(); return; }
        if(menuPage==MenuPage.SETTINGS){updateSettingsInput();return;}
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (menuPage == MenuPage.SETTINGS && settingsFromPause) {
                settingsFromPause = false; gameMode = GameMode.PAUSED;
            } else menuPage = MenuPage.MAIN;
            return;
        }
        if(menuPage==MenuPage.MAIN){
            if(Gdx.input.isKeyJustPressed(Input.Keys.UP)||Gdx.input.isKeyJustPressed(Input.Keys.W))lobbySelection=Math.floorMod(lobbySelection-1,LobbyView.CHOICE_COUNT);
            if(Gdx.input.isKeyJustPressed(Input.Keys.DOWN)||Gdx.input.isKeyJustPressed(Input.Keys.S))lobbySelection=(lobbySelection+1)%LobbyView.CHOICE_COUNT;
            if(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)){applyLobbyAction(lobbySelection);return;}
        }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;
        if (menuPage == MenuPage.MAIN) {
            for(int row=0;row<LobbyView.CHOICE_COUNT;row++)if(isMouseInside(mainMenuButtonBounds(row))){lobbySelection=row;applyLobbyAction(row);break;}
        } else if (menuPage == MenuPage.STAGE_SELECT) {
            for (int row = 0; row < STAGE_GODDESS_CHURCH; row++) {
                if (isMouseInside(subMenuButtonBounds(row))) { startStage(row + 1); return; }
            }
            if (isMouseInside(subMenuButtonBounds(STAGE_GODDESS_CHURCH))) menuPage = MenuPage.MAIN;
        }
    }

    private void leaveSettings(){
        settingsView.resetConfirm=false;
        if(settingsFromPause){settingsFromPause=false;gameMode=GameMode.PAUSED;syncPausePointer();}
        else menuPage=MenuPage.MAIN;
    }
    private void adjustSetting(GameSettings.Option option,int direction){
        if(option==GameSettings.Option.WINDOW_SIZE&&options.on(GameSettings.Option.FULLSCREEN)){settingsView.message="창 크기는 창 모드에서 바꿀 수 있습니다.";return;}
        options.change(option,direction);
        applySettings(option.tab==1&&option.ordinal()<=GameSettings.Option.FPS_LIMIT.ordinal());
        playAudio(GameAudio.Cue.UI_STEP);
        saveSettings();
        settingsView.message=displayChangeFailed?"화면 모드를 변경하지 못했습니다.":option.title+" · "+options.label(option)+" (저장됨)";
    }
    private void settingsFooter(int i){
        if(i==0){options.reset(settingsView.tab);applySettings(settingsView.tab==1);saveSettings();settingsView.message="현재 탭을 기본값으로 복원했습니다.";}
        else if(i==1){settingsView.resetConfirm=true;settingsView.confirmYes=false;}
        else if(i==2){waitingForKey=null;menuPage=MenuPage.CONTROLS;}
        else leaveSettings();
    }
    private void updateSettingsInput(){
        if(settingsView.resetConfirm){
            if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)){settingsView.resetConfirm=false;return;}
            if(Gdx.input.isKeyJustPressed(Input.Keys.LEFT)||Gdx.input.isKeyJustPressed(Input.Keys.RIGHT))settingsView.confirmYes=!settingsView.confirmYes;
            boolean click=Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
            if(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)&&settingsView.confirmYes||click&&isMouseInside(SettingsView.confirmBounds(true))){
                options.reset(-1);applySettings(true);saveSettings();settingsView.resetConfirm=false;settingsView.message="설정을 기본값으로 복원했습니다.";
            }else if(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)||click&&isMouseInside(SettingsView.confirmBounds(false)))settingsView.resetConfirm=false;
            return;
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)){leaveSettings();return;}
        if(Gdx.input.isKeyJustPressed(Input.Keys.TAB)||Gdx.input.isKeyJustPressed(Input.Keys.PAGE_DOWN)){settingsView.changeTab(settingsView.tab+1);return;}
        if(Gdx.input.isKeyJustPressed(Input.Keys.PAGE_UP)){settingsView.changeTab(settingsView.tab-1);return;}
        java.util.List<GameSettings.Option> rows=options.entries(settingsView.tab);
        if(Gdx.input.isKeyJustPressed(Input.Keys.UP))settingsView.selected=settingsView.selected<0?rows.size()+3:settingsView.selected-1;
        if(Gdx.input.isKeyJustPressed(Input.Keys.DOWN))settingsView.selected=settingsView.selected>=rows.size()+3?-1:settingsView.selected+1;
        if(Gdx.input.isKeyJustPressed(Input.Keys.LEFT)||Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)){
            int direction=Gdx.input.isKeyJustPressed(Input.Keys.LEFT)?-1:1;
            if(settingsView.selected<0)settingsView.focusTab(settingsView.tab+direction);
            else if(settingsView.selected<rows.size())adjustSetting(rows.get(settingsView.selected),direction);
            else settingsView.selected=rows.size()+Math.floorMod(settingsView.selected-rows.size()+direction,4);
            return;
        }
        if(Gdx.input.isKeyJustPressed(Input.Keys.ENTER)){
            if(settingsView.selected<0)settingsView.selected=0;
            else if(settingsView.selected<rows.size())adjustSetting(rows.get(settingsView.selected),1);
            else settingsFooter(settingsView.selected-rows.size());
            return;
        }
        if(!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT))return;
        for(int tab=0;tab<5;tab++)if(isMouseInside(SettingsView.tabBounds(tab))){settingsView.changeTab(tab);return;}
        for(int row=0;row<rows.size();row++)if(isMouseInside(SettingsView.rowBounds(row,rows.size()))){
            settingsView.selected=row;adjustSetting(rows.get(row),isMouseInside(SettingsView.arrowBounds(row,-1,rows.size()))?-1:1);return;
        }
        for(int i=0;i<4;i++)if(isMouseInside(SettingsView.footerBounds(i))){
            settingsView.selected=rows.size()+i;settingsFooter(i);
            return;
        }
    }

    private void updateResultScreenInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || Gdx.input.isKeyJustPressed(Input.Keys.LEFT)
                || Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) { resultPage = 1 - resultPage; return; }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) { applyResultAction(0); return; }
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) { restartGame(); return; }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) { returnToMainMenu(); return; }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;
        for (int page = 0; page < 2; page++) if (isMouseInside(ResultView.tabBounds(screenLeft(), page))) { resultPage = page; return; }
        for (int row = 0; row < 3; row++) {
            if (isMouseInside(resultButtonBounds(row))) { applyResultAction(row); return; }
        }
    }

    private void applyResultAction(int row) {
        if (row == 0) {
            if (lastResult != null && !lastResult.cleared()) retryStage(); else restartGame();
        } else if (row == 1) {
            if (lastResult != null && lastResult.cleared()) {
                returnToMainMenu(); menuPage = MenuPage.STAGE_SELECT;
            } else restartGame();
        } else returnToMainMenu();
    }

    private void applyLobbyAction(int row){
        playAudio(GameAudio.Cue.UI_CONFIRM);
        if(row==0)restartGame();
        else if(row==1)menuPage=MenuPage.STAGE_SELECT;
        else if(row==2) { onlineFromResult=false; onlineScreen.openRanking(online,1); menuPage=MenuPage.ONLINE; }
        else if(row==3) { onlineFromResult=false; onlineScreen.openAchievements(online); menuPage=MenuPage.ONLINE; }
        else if(row==4)menuPage=MenuPage.SETTINGS;
        else Gdx.app.exit();
    }

    private Rectangle mainMenuButtonBounds(int row) {
        return LobbyView.bounds(screenLeft(),row);
    }

    private Rectangle subMenuButtonBounds(int row) {
        return new Rectangle(screenLeft() + 55f, 222f - row * 48f, 210f, 40f);
    }

    private Rectangle resultButtonBounds(int row) {
        return ResultView.buttonBounds(screenLeft(), row);
    }

    private void drawMenuScreen() {

        uiViewport.apply();

        ScreenUtils.clear(0.03f, 0.03f, 0.06f, 1f);

        spriteBatch.setProjectionMatrix(uiCamera.combined);

        spriteBatch.begin();

        drawMenuBackground();

        if (gameMode == GameMode.MENU) {

            if (menuPage == MenuPage.MAIN) drawMainMenu();
            else if (menuPage == MenuPage.STAGE_SELECT) drawStageSelectMenu();
            else if (menuPage == MenuPage.SETTINGS) drawSettingsMenu();
            else if (menuPage == MenuPage.ONLINE) onlineScreen.draw(spriteBatch,uiFont,uiTheme,online);
            else drawControlsMenu();

        } else {

            drawResultMenu();
        }

        onlineScreen.drawToast(spriteBatch,uiFont,uiTheme,online);
        spriteBatch.end();

    }

    private void drawMenuBackground() {

        if (mainMenuBackgroundTexture != null) {
            spriteBatch.draw(mainMenuBackgroundTexture, screenLeft(), 0f,
                    VIEW_WIDTH, VIEW_HEIGHT);
        }
    }

    private void drawMainMenu() {
        int mx=Gdx.input.getX(),my=Gdx.input.getY();
        if(mx!=lobbyMouseX||my!=lobbyMouseY){
            for(int i=0;i<LobbyView.CHOICE_COUNT;i++)if(isMouseInside(mainMenuButtonBounds(i)))lobbySelection=i;
            lobbyMouseX=mx;lobbyMouseY=my;
        }
        lobbyView.draw(spriteBatch,uiFont,uiTheme,screenLeft(),lobbySelection,
                Gdx.input.isButtonPressed(Input.Buttons.LEFT),moonTime,clearRecords.read(1));
    }

    private void drawStageSelectMenu() {
        float left = screenLeft();
        uiTheme.rect(spriteBatch, left, 0, 640, 360, com.badlogic.gdx.graphics.Color.BLACK, .42f);
        uiTheme.text(spriteBatch, uiFont, "지역 선택", left + 55, 328, 1.15f, UiTheme.TEXT, 260);
        uiTheme.text(spriteBatch, uiFont, "연습할 지역을 선택하세요.", left + 55, 296, .65f, UiTheme.MUTED, 260);
        String[] names = {"신록의 폐허", "성벽", "잿빛 전장", "여신의 교회"};
        previewStage = MathUtils.clamp(previewStage, 1, names.length);
        for (int row = 0; row < names.length; row++) {
            if (isMouseInside(subMenuButtonBounds(row))) previewStage = row + 1;
            drawMenuButton(subMenuButtonBounds(row), "0" + (row + 1) + "  " + names[row]);
        }
        drawMenuButton(subMenuButtonBounds(names.length), "돌아가기");
        int index = previewStage - 1;
        uiTheme.panel(spriteBatch, left + 300, 40, 310, 248);
        uiTheme.text(spriteBatch, uiFont, "지역 " + previewStage, left + 314, 273, .6f, UiTheme.GOLD, 280);
        String[] difficulty = {"입문", "보통", "어려움", "보스"};
        uiTheme.text(spriteBatch, uiFont, "난이도: " + difficulty[index], left + 450, 273, .6f, UiTheme.MUTED, 146);
        Texture[] previews = {stage1BackgroundTexture, stage2BackgroundTexture, stage3BackgroundTexture,
                goddessChurchBackgroundTexture};
        float packed = spriteBatch.getPackedColor();
        spriteBatch.setColor(com.badlogic.gdx.graphics.Color.WHITE);
        spriteBatch.draw(previews[index], left + 314, 130, 282, 126);
        spriteBatch.setPackedColor(packed);
        uiTheme.text(spriteBatch, uiFont, names[index], left + 314, 116, 1f, UiTheme.TEXT, 282);
        String[] focus = {"순례자의 선택 시련 / 가면 나방", "등불지기 / 기사와 등불 사수",
                "봉합자의 선택 시련 / 낙하 바늘", "일식의 처형자 / 대검 4패턴"};
        uiTheme.text(spriteBatch, uiFont, focus[index], left + 314, 95, .65f, UiTheme.MUTED, 282);
        uiTheme.text(spriteBatch, uiFont, "해당 지역의 권장 강화 상태로 시작합니다.", left + 314, 70, .6f, UiTheme.GOLD, 282);
        ClearRecords.Summary record = clearRecords.read(previewStage);
        uiTheme.text(spriteBatch, uiFont, record.exists() ? "최고 기록 " + JourneyView.time(record.bestSeconds())
                + " / 클리어 " + record.clears() : "이 지역에서 시작한 클리어 기록이 없습니다.",
                left + 314, 53, .52f, UiTheme.MUTED, 282);
    }

    private Rectangle controlBounds(int index) {
        int rows = (KeyBindings.Action.values().length + 1) / 2;
        return new Rectangle(30f + (index / rows) * 298f, 250f - (index % rows) * 29f, 282f, 26f);
    }

    private void updateControlsInput() {
        if (waitingForKey != null) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                waitingForKey = null;
                keyMessage = "키 변경을 취소했습니다.";
                return;
            }
            for (int key = 1; key <= Input.Keys.MAX_KEYCODE; key++) {
                if (!Gdx.input.isKeyJustPressed(key)) continue;
                if (!KeyBindings.valid(key)) {
                    keyMessage = "Esc, Enter, Tab은 메뉴 전용 키입니다.";
                    return;
                }
                KeyBindings.bind(waitingForKey, key, true);
                keyMessage = waitingForKey.label + ": " + KeyBindings.name(waitingForKey) + " (저장됨)";
                waitingForKey = null;
                return;
            }
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            menuPage = MenuPage.SETTINGS;
            return;
        }
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) return;
        for (KeyBindings.Action action : KeyBindings.Action.values()) {
            if (isMouseInside(controlBounds(action.ordinal()))) {
                waitingForKey = action;
                keyMessage = action.label + "에 사용할 키를 누르세요. (Esc 취소)";
                return;
            }
        }
        if (isMouseInside(new Rectangle(160f, 15f, 150f, 36f))) {
            KeyBindings.reset(true);
            keyMessage = "기본 키 설정으로 복원했습니다.";
        } else if (isMouseInside(new Rectangle(330f, 15f, 150f, 36f))) menuPage = MenuPage.SETTINGS;
    }

    private void drawControlsMenu() {
        uiTheme.panel(spriteBatch, 16, 8, 608, 338);
        uiTheme.centered(spriteBatch, uiFont, "키 설정", new Rectangle(160, 309, 320, 27), 1.1f, UiTheme.GOLD);
        uiTheme.centered(spriteBatch, uiFont, "중복 키는 서로 교환됩니다. Esc / Enter / Tab은 변경할 수 없습니다.",
                new Rectangle(30, 285, 580, 18), .61f, UiTheme.MUTED);
        for (KeyBindings.Action action : KeyBindings.Action.values()) {
            Rectangle b = controlBounds(action.ordinal());
            boolean active = waitingForKey == action || isMouseInside(b);
            uiTheme.button(spriteBatch, uiFont, b, "", true, active, false, .8f);
            uiTheme.label(spriteBatch, uiFont, action.label, new Rectangle(b.x + 4, b.y, 138, b.height),
                    .8f, UiTheme.TEXT, com.badlogic.gdx.utils.Align.left);
            String name = waitingForKey == action ? "입력 대기..." : KeyBindings.name(action);
            uiTheme.label(spriteBatch, uiFont, name, new Rectangle(b.x + 142, b.y, 136, b.height),
                    .78f, active ? UiTheme.GOLD : UiTheme.TEXT, com.badlogic.gdx.utils.Align.right);
        }
        uiTheme.label(spriteBatch, uiFont, keyMessage, new Rectangle(24, 52, 592, 20),
                .65f, UiTheme.MUTED, com.badlogic.gdx.utils.Align.left);
        drawMenuButton(new Rectangle(160f, 15f, 150f, 36f), "기본값 복원");
        drawMenuButton(new Rectangle(330f, 15f, 150f, 36f), "돌아가기");
    }


    private void drawSettingsMenu(){
        int hovered=-1,tab=-1,footer=-1;
        int count=options.entries(settingsView.tab).size();
        for(int i=0;i<count;i++)if(isMouseInside(SettingsView.rowBounds(i,count)))hovered=i;
        for(int i=0;i<5;i++)if(isMouseInside(SettingsView.tabBounds(i)))tab=i;
        for(int i=0;i<4;i++)if(isMouseInside(SettingsView.footerBounds(i)))footer=i;
        settingsView.draw(spriteBatch,uiFont,uiTheme,options,hovered,tab,footer,Gdx.input.isButtonPressed(Input.Buttons.LEFT));
    }
    private void syncSettingAliases(){
        musicVolume=options.volume(GameSettings.Option.MUSIC);effectsVolume=options.volume(GameSettings.Option.EFFECTS);
        musicMuted=options.on(GameSettings.Option.MUTE);showScreenControls=options.on(GameSettings.Option.SCREEN_CONTROLS);
    }
    private void applySettings(boolean display){
        displayChangeFailed=false;
        syncSettingAliases();applyMusicVolume();
        if(player!=null)player.clearActionInput();cameraLook.reset();
        if(display){
            Gdx.graphics.setVSync(options.on(GameSettings.Option.VSYNC));Gdx.graphics.setForegroundFPS(options.fpsLimit());
            boolean success=true;
            if(options.on(GameSettings.Option.FULLSCREEN)){
                if(!Gdx.graphics.isFullscreen())success=Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            }else{
                com.badlogic.gdx.Graphics.DisplayMode mode=Gdx.graphics.getDisplayMode();
                float fit=Math.min(1,Math.min((mode.width-30f)/options.windowWidth(),(mode.height-70f)/options.windowHeight()));
                int width=Math.max(640,Math.round(options.windowWidth()*fit)),height=Math.max(360,Math.round(options.windowHeight()*fit));
                if(Gdx.graphics.isFullscreen()||Gdx.graphics.getWidth()!=width||Gdx.graphics.getHeight()!=height)success=Gdx.graphics.setWindowedMode(width,height);
            }
            if(!success){displayChangeFailed=true;options.set(GameSettings.Option.FULLSCREEN,Gdx.graphics.isFullscreen()?1:0);settingsView.message="화면 모드를 변경하지 못했습니다.";}
        }
    }
    private float effectiveEffects(){
        return !focused&&options.on(GameSettings.Option.BLUR_MUTE)?0:effectsVolume*options.volume(GameSettings.Option.MASTER);
    }
    private void applyMusicVolume(){
        float volume=musicMuted||!focused&&options.on(GameSettings.Option.BLUR_MUTE)?0:musicVolume*options.volume(GameSettings.Option.MASTER);
        if(backgroundMusic!=null)backgroundMusic.setVolume(volume*(float)Math.cos(bossMusicMix*Math.PI/2));
        if(bossMusic!=null)bossMusic.setVolume(volume*(float)Math.sin(bossMusicMix*Math.PI/2));
        if(gameAudio!=null)gameAudio.effects(effectiveEffects());
    }
    private void saveSettings(){
        options.set(GameSettings.Option.MUSIC,Math.round(musicVolume*100));options.set(GameSettings.Option.EFFECTS,Math.round(effectsVolume*100));
        options.set(GameSettings.Option.MUTE,musicMuted?1:0);options.set(GameSettings.Option.SCREEN_CONTROLS,showScreenControls?1:0);
        options.save(preferences);
    }
    public void focusChanged(boolean hasFocus){
        focused=hasFocus;applyMusicVolume();
        if(!hasFocus&&gameAudio!=null)gameAudio.stopCharge();
        if(!hasFocus&&gameMode==GameMode.PLAYING&&player!=null){
            player.clearActionInput();cameraLook.cancelHold();
            if(options.on(GameSettings.Option.AUTO_PAUSE))pauseGame();
        }
    }
    @Override public void pause(){focusChanged(false);}
    @Override public void resume(){focusChanged(true);}

    private void drawResultMenu() {
        int hovered = -1;
        for (int row = 0; row < 3; row++) {
            if (isMouseInside(resultButtonBounds(row))) hovered = row;
        }
        resultView.draw(spriteBatch, uiFont, screenLeft(), lastResult, hovered,
                Gdx.input.isButtonPressed(Input.Buttons.LEFT), resultPage);
    }

    private void drawMenuButton(Rectangle bounds, String label) {
        boolean hovered = isMouseInside(bounds);
        uiTheme.button(spriteBatch, uiFont, bounds, label, true, hovered,
                hovered && Gdx.input.isButtonPressed(Input.Buttons.LEFT), 1f);
    }

    @Override

    public void resize(

            int width,

            int height) {

        uiViewport.update(width, height, false);
        viewport.update(

                width,

                height,

                false

        );

    }

    @Override

    public void dispose() {
        if (online != null) online.close();

        disposeGameObjects();

        shapeRenderer.dispose();
        stageScenery.close();
        if(groundArt!=null)groundArt.close();
        gimmicks.close();

        spriteBatch.dispose();

        stage1BackgroundTexture.dispose();

        stage1GroundTileTexture.dispose();

        stage2BackgroundTexture.dispose();

        stage2GroundTileTexture.dispose();

        stage3BackgroundTexture.dispose();

        stage3GroundTileTexture.dispose();

        goddessChurchBackgroundTexture.dispose();

        goddessChurchGroundTileTexture.dispose();

        platformTileTexture.dispose();

        if(moonRelics!=null) moonRelics.close();
        if(worldProps!=null)worldProps.close();

        if (merchantInteractIcon != null) merchantInteractIcon.dispose();

        if (goldIcon != null) goldIcon.dispose();

        if (attackUpgradeIcon != null) attackUpgradeIcon.dispose();

        if (healthUpgradeIcon != null) healthUpgradeIcon.dispose();

        if (healPotionIcon != null) healPotionIcon.dispose();

        if (attackPotionIcon != null) attackPotionIcon.dispose();
        if(speedPotionIcon!=null)speedPotionIcon.dispose();

        if (mainMenuBackgroundTexture != null) mainMenuBackgroundTexture.dispose();

        uiFont.dispose();
        fontGenerator.dispose();
        gameHud.dispose();
        uiTheme.dispose();
        shopView.dispose();
        resultView.dispose();
        pauseView.dispose();
        stageTransition.dispose();
        if(gameAudio!=null)gameAudio.dispose();
        if(bossMusic!=null){bossMusic.stop();bossMusic.dispose();}

        if (backgroundMusic != null) {

            backgroundMusic.stop();

            backgroundMusic.dispose();

        }

    }

}
