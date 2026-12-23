package test;

import static org.junit.Assert.*;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import javafx.application.Platform;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import main.controller.MonsterManager;
import main.controller.PlayModeController;
import main.model.*;
import main.utils.Grid;
import main.utils.Tile;
import main.view.PlayModeView;

/** Runs the real game loop on a scene that is never shown, and plays it with key events. */
public class PlayModeFlowTest {
    private static final long SECOND = 1_000_000_000L;

    private PlayModeController controller;
    private Hero hero;

    @BeforeClass
    public static void initJavaFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException e) {
            // Already started by another test class
        }
    }

    @Before
    public void startGame() throws Exception {
        onFxThread(() -> {
            Grid hall = new Grid(10, 9, 32, 32, 10, 40);
            hall.changeTileWithIndex(0, 0, 'B');
            PlayModeController.earthHall = hall;
            PlayModeController.airHall = hall;

            controller = new PlayModeController();
            controller.initializePlayMode();
            controller.initialize(controller.getView().getScene());
            hero = controller.getHero();

            // Put the hero in a known place and keep random monsters away
            Grid grid = controller.getPlayModeGrid();
            grid.changeTileWithIndex(hero.getPosX(), hero.getPosY(), 'E');
            hero.setPosX(9);
            hero.setPosY(8);
            Tile heroTile = grid.findTileWithIndex(9, 8);
            hero.targetX = heroTile.getLeftSide();
            hero.targetY = heroTile.getTopSide();
            grid.changeTileWithIndex(9, 8, 'R');
            PlayModeController.time = 1000;
            set("gameStarted", true);
            set("lastMonsterSpawnTime", Long.MAX_VALUE / 2);

            controller.startGameLoop();
            return null;
        });
        waitForFrames();
    }

    @After
    public void stopGame() throws Exception {
        onFxThread(() -> call("stopGameLoop"));
    }

    @Test
    public void testOneKeyPressUsesOneLuringGem() throws Exception {
        fillBag(Enchantment.Type.LURING_GEM, 3);

        press(KeyCode.B);
        assertEquals(2, bag().size());

        press(KeyCode.B);
        assertEquals("The first gem has not been thrown yet", 2, bag().size());
    }

    @Test
    public void testLuringAFighterInMidStepKeepsTheGridConsistent() throws Exception {
        Grid grid = controller.getPlayModeGrid();
        fillBag(Enchantment.Type.LURING_GEM, 1);

        FighterMonster fighter = onFxThread(() -> {
            MonsterManager manager = (MonsterManager) get("monsterManager");
            FighterMonster monster = (FighterMonster) manager.createMonster(4, 4, MonsterType.FIGHTER, 0);
            Tile next = grid.findTileWithIndex(5, 4);
            grid.changeTileWithIndex(4, 4, '?');
            next.changeTileType('?');
            monster.targetX = next.getLeftSide();
            monster.isMoving = true;
            monster.movingDirection = Directions.EAST;
            monster.lastMovedTime = Long.MAX_VALUE / 2; // No step of its own after this one
            pressNow(KeyCode.B);
            pressNow(KeyCode.W);
            return monster;
        });
        Grid saved = onFxThread(controller::resolveAllMovingCharacters);
        assertEquals("Saving during the pull must work", 'F', saved.findTileWithIndex(4, 3).getTileType());

        Thread.sleep(700);
        assertEquals(4, fighter.posX);
        assertEquals(3, fighter.posY);
        assertEquals(grid.findTileWithIndex(4, 3).getLeftSide(), fighter.currentX);
        assertEquals(grid.findTileWithIndex(4, 3).getTopSide(), fighter.currentY);
        assertEquals('F', grid.findTileWithIndex(4, 3).getTileType());
        assertEquals('E', grid.findTileWithIndex(4, 4).getTileType());
        assertEquals('E', grid.findTileWithIndex(5, 4).getTileType());
    }

    @Test
    public void testCollectedEnchantmentNoLongerTouchesItsTile() throws Exception {
        Grid grid = controller.getPlayModeGrid();
        onFxThread(() -> {
            Enchantment enchantment = addEnchantment(3, 3, 0.3);
            call("collectEnchantment", enchantment);
            grid.changeTileWithIndex(3, 3, 'F'); // Somebody walks onto the tile
            return null;
        });

        Thread.sleep(600);
        assertEquals('F', grid.findTileWithIndex(3, 3).getTileType());
        assertEquals(List.of(Enchantment.Type.REVEAL), bag());
    }

    @Test
    public void testUncollectedEnchantmentDisappearsButNotDuringAPause() throws Exception {
        Grid grid = controller.getPlayModeGrid();
        onFxThread(() -> {
            addEnchantment(3, 3, 1);
            return null;
        });

        press(KeyCode.ESCAPE);
        Thread.sleep(1200);
        assertEquals(Enchantment.getChar(Enchantment.Type.REVEAL), grid.findTileWithIndex(3, 3).getTileType());

        press(KeyCode.ESCAPE);
        Thread.sleep(1200);
        assertEquals('E', grid.findTileWithIndex(3, 3).getTileType());
    }

    @Test
    public void testPauseStopsRevealAndCloak() throws Exception {
        fillBag(Enchantment.Type.REVEAL, 1);
        press(KeyCode.R);
        fillBag(Enchantment.Type.CLOAK_OF_PROTECTION, 1);
        press(KeyCode.P);
        onFxThread(() -> {
            long end = (long) get("adjustedNow") + SECOND;
            set("revealEndTime", end);
            set("cloakEndTime", end);
            return null;
        });

        press(KeyCode.ESCAPE);
        assertEquals(false, get("isRunning"));
        Thread.sleep(1200);
        press(KeyCode.ESCAPE);
        waitForFrames();
        assertEquals(true, get("isRunning"));
        assertNotNull(get("revealHighlight"));
        assertTrue(hero.isProtectedFrom(MonsterType.ARCHER));

        Thread.sleep(1200);
        assertNull(get("revealHighlight"));
        assertFalse(hero.isProtectedFrom(MonsterType.ARCHER));
    }

    @Test
    public void testPauseDoesNothingWhileTheLoopIsStoppedForAnotherReason() throws Exception {
        onFxThread(() -> call("stopGameLoop")); // As in the hall change

        press(KeyCode.ESCAPE);

        assertEquals(false, get("isRunning"));
        assertEquals(false, get("isPaused"));
        assertEquals(0L, get("totalPausedTime"));
    }

    @Test
    public void testTabDoesNotTakeTheArrowKeysFromTheHero() throws Exception {
        onFxThread(() -> {
            Scene scene = controller.getView().getScene();
            for (KeyCode code : List.of(KeyCode.TAB, KeyCode.LEFT)) {
                Event.fireEvent(scene.getFocusOwner() == null ? scene.getRoot() : scene.getFocusOwner(),
                        new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
            }
            return null;
        });

        Thread.sleep(500);
        assertTrue("The hero should walk left", hero.getPosX() < 9);
    }

    @Test
    public void testEnchantmentsAreNotHallObjects() {
        for (Enchantment.Type type : Enchantment.Type.values()) {
            char c = Enchantment.getChar(type);
            assertFalse("The rune could move under " + type, Grid.isHallObjectTileType(c));
            assertEquals(type, Enchantment.getTypeFromChar(c));
        }
        assertNull(Enchantment.getTypeFromChar('E'));
    }

    @Test
    public void testLivesCarryOverToTheNextHall() throws Exception {
        onFxThread(() -> {
            hero.setRemaningLives(1);
            controller.initializePlayMode();
            return null;
        });

        assertEquals(HallType.AIR, get("hallType"));
        assertNotSame(hero, controller.getHero());
        assertEquals(1, controller.getHero().getLiveCount());
        HBox hearts = (HBox) onFxThread(() -> {
            Field field = PlayModeView.class.getDeclaredField("heartsContainer");
            field.setAccessible(true);
            return field.get(controller.getView());
        });
        assertEquals(1, hearts.getChildren().size());
    }

    @Test
    public void testWhatIsFurtherDownTheScreenIsDrawnInFront() throws Exception {
        PlayModeView view = controller.getView();
        onFxThread(() -> {
            int nodesBefore = view.getPane().getChildren().size();
            MonsterManager manager = (MonsterManager) get("monsterManager");
            Monster behind = manager.createMonster(4, 3, MonsterType.FIGHTER, 0);
            Monster inFront = manager.createMonster(4, 4, MonsterType.FIGHTER, 0);

            assertTrue(inFront.monsterView.getViewOrder() < behind.monsterView.getViewOrder());
            assertTrue("The wall at the bottom covers everybody",
                    view.bottomWalls.getViewOrder() < inFront.monsterView.getViewOrder());
            assertEquals("Nothing else is drawn again", nodesBefore + 2, view.getPane().getChildren().size());

            controller.removeMonster(behind);
            controller.removeMonster(inFront);
            return null;
        });
    }

    @Test
    public void testGameFitsTheScreenAndClicksHitTheRightTile() throws Exception {
        PlayModeView view = controller.getView();
        for (double[] size : new double[][] {{1920, 1080}, {1366, 768}, {1280, 720}, {1024, 768}, {2560, 1440}}) {
            onFxThread(() -> {
                view.fitTo(size[0], size[1]);
                for (Tile corner : List.of(controller.getPlayModeGrid().findTileWithIndex(0, 0),
                        controller.getPlayModeGrid().findTileWithIndex(9, 8))) {
                    Point2D click = view.getPane().localToScene(corner.getLeftSide() + 5, corner.getTopSide() + 5);
                    Event.fireEvent(view.getScene().getRoot(), new MouseEvent(MouseEvent.MOUSE_CLICKED,
                            click.getX(), click.getY(), click.getX(), click.getY(), MouseButton.PRIMARY, 1,
                            false, false, false, false, true, false, false, true, false, true, null));
                    assertSame(corner, controller.getPlayModeGrid()
                            .findTileUsingCoordinates((double) get("mouseX"), (double) get("mouseY")));
                }

                Bounds walls = view.getPane().localToScene(view.topWalls.getBoundsInParent());
                Bounds door = view.getPane().localToScene(view.bottomWalls.getBoundsInParent());
                Bounds buttons = view.exitButton.localToScene(view.exitButton.getBoundsInLocal());
                String message = "Everything must be visible at " + size[0] + "x" + size[1];
                assertTrue(message, walls.getMinX() >= 0 && walls.getMinY() >= 0);
                assertTrue(message, door.getMaxY() <= size[1] && buttons.getMaxX() <= size[0]);
                return null;
            });
        }
    }

    /** Adds a reveal enchantment that has the given number of seconds left. */
    private Enchantment addEnchantment(int x, int y, double secondsLeft) throws Exception {
        long spawnTime = (long) get("adjustedNow") - 6 * SECOND + (long) (secondsLeft * SECOND);
        Enchantment enchantment = new Enchantment(Enchantment.Type.REVEAL, x, y, spawnTime);
        controller.getPlayModeGrid().changeTileWithIndex(x, y, enchantment.getChar());
        call("addEnchantmentToHall", enchantment);
        return enchantment;
    }

    private void fillBag(Enchantment.Type type, int count) throws Exception {
        Inventory inventory = (Inventory) get("inventory");
        inventory.clear();
        for (int i = 0; i < count; i++) {
            inventory.addEnchantment(type);
        }
    }

    private List<Enchantment.Type> bag() throws Exception {
        return ((Inventory) get("inventory")).getEnchantments();
    }

    private void press(KeyCode code) throws Exception {
        Thread.sleep(320); // Escape ignores presses that follow each other too quickly
        onFxThread(() -> {
            pressNow(code);
            return null;
        });
    }

    private void pressNow(KeyCode code) {
        Scene scene = controller.getView().getScene();
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false));
        Event.fireEvent(scene, new KeyEvent(KeyEvent.KEY_RELEASED, "", "", code, false, false, false, false));
    }

    private static void waitForFrames() throws Exception {
        Thread.sleep(100);
    }

    private static <T> T onFxThread(Callable<T> action) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(action.call());
            } catch (Throwable e) {
                result.completeExceptionally(e);
            }
        });
        return result.get(10, TimeUnit.SECONDS);
    }

    private Object get(String name) throws Exception {
        Field field = PlayModeController.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(controller);
    }

    private void set(String name, Object value) throws Exception {
        Field field = PlayModeController.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(controller, value);
    }

    private Object call(String name, Object... args) throws Exception {
        for (Method method : PlayModeController.class.getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == args.length) {
                method.setAccessible(true);
                return method.invoke(controller, args);
            }
        }
        throw new NoSuchMethodException(name);
    }
}
