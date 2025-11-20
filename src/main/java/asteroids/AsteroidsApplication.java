package asteroids;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.stage.Stage;

/**
 *
 * @author mdyus_m6goiqw
 */
public class AsteroidsApplication extends Application {

    public static int WIDTH = 300;
    public static int HEIGHT = 200;
    private Map<String, Integer> playerScores;
    private String currentPlayer;

    public AsteroidsApplication() {
        this.playerScores = new HashMap();
        this.currentPlayer = "";
    }

    @Override
    public void start(Stage stage) throws Exception {

        String topPlayer = "";
        int topScore = 0;
        try {
            Scanner fileReader = new Scanner(Paths.get("players.txt"));
            while (fileReader.hasNextLine()) {
                String line = fileReader.nextLine().trim();
                if (line.isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                String username = parts[0];
                int score = Integer.valueOf(parts[1]);
                this.playerScores.put(username, score);

                if (score > topScore) {
                    topScore = score;
                    topPlayer = username;
                }
            }
        } catch (IOException e) {
            System.out.println("Unable to load highscores: " + e);
        }

        VBox highscoreDisplay = new VBox();
        Text highscoreText = new Text(10, 20, "Highscore");
        highscoreText.setFill(Color.RED);
        Text highscoreValue = new Text(10, 20, topPlayer + " - " + topScore);
        highscoreDisplay.getChildren().addAll(highscoreText, highscoreValue);
        highscoreDisplay.setAlignment(Pos.TOP_LEFT);
        highscoreDisplay.setPadding(new Insets(10));

        VBox startMenu = new VBox();
        Text startTitle = new Text("ASTEROIDS!");
        startTitle.setFill(Color.PURPLE);
        startTitle.setStyle("-fx-font-weight: bold");
        startTitle.setFont(new Font(30));
        TextField usernameField = new TextField("Enter your username");
        Button startButton = new Button("Start");
        startMenu.getChildren().addAll(startTitle, usernameField, startButton);
        startMenu.setPrefSize(WIDTH, HEIGHT);
        startMenu.setPadding(new Insets(30, 30, 30, 30));
        startMenu.setSpacing(15);
        startMenu.setAlignment(Pos.CENTER);

        BorderPane mainMenu = new BorderPane();
        mainMenu.setTop(highscoreDisplay);
        mainMenu.setCenter(startMenu);

        BorderPane gamePane = new BorderPane();
        gamePane.setPrefSize(WIDTH, HEIGHT);

        Scene mainScene = new Scene(mainMenu);
        Scene gameScene = new Scene(gamePane);

        startButton.setOnAction(event -> {
            String user = usernameField.getText().trim();
            if (user.isEmpty()) {
                user = "Anonymous";
            }
            currentPlayer = user;
            stage.setScene(gameScene);
        });

        Text pointsText = new Text(10, 20, "Score: 0");
        gamePane.getChildren().add(pointsText);
        AtomicInteger points = new AtomicInteger();
        Ship ship = new Ship(WIDTH / 2, HEIGHT / 2);
        List<Projectile> projectiles = new ArrayList();
        List<Asteroid> asteroids = new ArrayList();
        for (int i = 0; i < 5; i++) {
            Random randy = new Random();
            Asteroid asteroid = new Asteroid(randy.nextInt(WIDTH / 3), randy.nextInt(HEIGHT));
            asteroids.add(asteroid);
        }
        gamePane.getChildren().add(ship.getCharacter());
        asteroids.forEach(asteroid -> gamePane.getChildren().add(asteroid.getCharacter()));

        Map<KeyCode, Boolean> pressedKeys = new HashMap();

        gameScene.setOnKeyPressed(event -> {
            pressedKeys.put(event.getCode(), Boolean.TRUE);
        });

        gameScene.setOnKeyReleased(event -> {
            pressedKeys.put(event.getCode(), Boolean.FALSE);
        });

        new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (pressedKeys.getOrDefault(KeyCode.LEFT, Boolean.FALSE) || pressedKeys.getOrDefault(KeyCode.A, Boolean.FALSE)) {
                    ship.turnLeft();
                }
                if (pressedKeys.getOrDefault(KeyCode.RIGHT, Boolean.FALSE) || pressedKeys.getOrDefault(KeyCode.D, Boolean.FALSE)) {
                    ship.turnRight();
                }
                if (pressedKeys.getOrDefault(KeyCode.UP, Boolean.FALSE) || pressedKeys.getOrDefault(KeyCode.W, Boolean.FALSE)) {
                    ship.accelerate();
                }

                if (pressedKeys.getOrDefault(KeyCode.SPACE, Boolean.FALSE) && projectiles.size() < 3) {
                    Projectile projectile = new Projectile((int) ship.getCharacter().getTranslateX(), (int) ship.getCharacter().getTranslateY());
                    projectile.getCharacter().setRotate(ship.getCharacter().getRotate());
                    projectiles.add(projectile);
                    projectile.accelerate();
                    projectile.setMovement(projectile.getMovement().normalize().multiply(3));
                    gamePane.getChildren().add(projectile.getCharacter());

                }

                asteroids.forEach(asteroid -> {
                    if (ship.collide(asteroid)) {
                        int finalScore = points.get();
                        int oldScore = playerScores.getOrDefault(currentPlayer, 0);
                        playerScores.put(currentPlayer, Math.max(oldScore, finalScore));
                        try (PrintWriter fileWriter = new PrintWriter("players.txt")) {
                            playerScores.forEach((username, highscore)
                                    -> fileWriter.println(username + "," + highscore)
                            );
                        } catch (IOException ex) {
                            System.out.println("Unable to save highscores: " + ex);
                        }

                        Rectangle rect = new Rectangle(WIDTH, 50);
                        rect.setFill(Color.BLACK);
                        rect.setOpacity(0.75);
                        Text endText = new Text("Game Over");
                        endText.setStyle("-fx-font-weight: bold");
                        endText.setFont(new Font(30));
                        endText.setFill(Color.RED);
                        StackPane overlay = new StackPane();
                        overlay.getChildren().addAll(rect, endText);
                        gamePane.setCenter(overlay);

                        stop();
                    }
                });

                ship.move();
                asteroids.forEach(asteroid -> asteroid.move());
                projectiles.forEach(projectile -> projectile.move());

                projectiles.forEach(projectile -> {
                    asteroids.forEach(asteroid -> {
                        if (projectile.collide(asteroid)) {
                            projectile.setAlive(false);
                            asteroid.setAlive(false);
                        }
                    });
                    if (!projectile.isAlive()) {
                        pointsText.setText("Score: " + points.addAndGet(100));
                    }
                });

                projectiles.stream()
                        .filter(projectile -> !projectile.isAlive())
                        .forEach(projectile -> gamePane.getChildren().remove(projectile.getCharacter()));
                projectiles.removeAll(projectiles.stream()
                        .filter(projectile -> !projectile.isAlive())
                        .collect(Collectors.toList()));

                asteroids.stream()
                        .filter(asteroid -> !asteroid.isAlive())
                        .forEach(asteroid -> gamePane.getChildren().remove(asteroid.getCharacter()));
                asteroids.removeAll(asteroids.stream()
                        .filter(asteroid -> !asteroid.isAlive())
                        .collect(Collectors.toList()));
                if (Math.random() < 0.005) {
                    Asteroid asteroid = new Asteroid(WIDTH, HEIGHT);
                    if (!asteroid.collide(ship)) {
                        asteroids.add(asteroid);
                        gamePane.getChildren().add(asteroid.getCharacter());
                    }
                }
            }
        }.start();

        stage.setTitle("Asteroids!");
        stage.setScene(mainScene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(AsteroidsApplication.class);
    }
}
