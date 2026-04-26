import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.Random;
import javax.sound.sampled.*;
import javax.imageio.ImageIO;

public class FlappyBird extends JPanel implements ActionListener, MouseListener, KeyListener {
    // Game constants
    private static final int WIDTH = 300;
    private static final int HEIGHT = 500;
    private static final int TIMER_DELAY = 16;
    private static final int GROUND_Y = 420;
    private static final int PIPE_WIDTH = 52;
    private static final int PIPE_GAP = 120;
    private static final int BIRD_SIZE = 34;
    private static final int BIRD_X = 80;
    
    // Game state variables
    private int p1x = WIDTH + 50;
    private int p1y = 0;
    private int p3x = WIDTH + 200;
    private int p3y = 0;
    private double by = HEIGHT/2.0;
    private boolean gameon = false;
    private int flapanim = 0;
    private Random random = new Random();
    private double velocity = 0;
    private final double gravity = 0.4;
    private final double jumpStrength = -7.0;
    private int score = 0;
    private int highscore = 0;
    
    // Images
    private BufferedImage birdMidflap, birdUpflap, birdDownflap;
    private BufferedImage pipeGreen, pipeGreen2, base;
    private BufferedImage backgroundDay, mainmenu;
    
    // Audio
    private byte[] hitSoundBytes, pointSoundBytes, wingSoundBytes;
    
    // Font
    private Font gameFont;
    
    private BufferedImage offscreen;
    
    public FlappyBird() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.WHITE);
        addMouseListener(this);
        addKeyListener(this);
        setFocusable(true);
        requestFocusInWindow();
        
        gameFont = new Font("Arial", Font.BOLD, 16);
        offscreen = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        
        loadResourcesFromClasspath();
        loadHighscore();
        
        Timer timer = new Timer(TIMER_DELAY, this);
        timer.setCoalesce(true);
        timer.start();
    }
    
    private void loadResourcesFromClasspath() {
        try {
            // Load images - try multiple paths
            birdMidflap = loadImageResource("assets/yellowbird-midflap.gif");
            if (birdMidflap == null) birdMidflap = loadImageResource("/assets/yellowbird-midflap.gif");
            if (birdMidflap == null) birdMidflap = loadImageResource("yellowbird-midflap.gif");
            
            birdUpflap = loadImageResource("assets/yellowbird-upflap.gif");
            if (birdUpflap == null) birdUpflap = loadImageResource("/assets/yellowbird-upflap.gif");
            if (birdUpflap == null) birdUpflap = loadImageResource("yellowbird-upflap.gif");
            
            birdDownflap = loadImageResource("assets/yellowbird-downflap.gif");
            if (birdDownflap == null) birdDownflap = loadImageResource("/assets/yellowbird-downflap.gif");
            if (birdDownflap == null) birdDownflap = loadImageResource("yellowbird-downflap.gif");
            
            pipeGreen = loadImageResource("assets/pipe-green.gif");
            if (pipeGreen == null) pipeGreen = loadImageResource("/assets/pipe-green.gif");
            if (pipeGreen == null) pipeGreen = loadImageResource("pipe-green.gif");
            
            pipeGreen2 = loadImageResource("assets/pipe-green2.gif");
            if (pipeGreen2 == null) pipeGreen2 = loadImageResource("/assets/pipe-green2.gif");
            if (pipeGreen2 == null) pipeGreen2 = loadImageResource("pipe-green2.gif");
            
            base = loadImageResource("assets/base.gif");
            if (base == null) base = loadImageResource("/assets/base.gif");
            if (base == null) base = loadImageResource("base.gif");
            
            backgroundDay = loadImageResource("assets/background-day.gif");
            if (backgroundDay == null) backgroundDay = loadImageResource("/assets/background-day.gif");
            if (backgroundDay == null) backgroundDay = loadImageResource("background-day.gif");
            
            mainmenu = loadImageResource("assets/mainmenu.gif");
            if (mainmenu == null) mainmenu = loadImageResource("/assets/mainmenu.gif");
            if (mainmenu == null) mainmenu = loadImageResource("mainmenu.gif");
            
            // Load sounds
            hitSoundBytes = loadSoundResource("assets/hit.wav");
            if (hitSoundBytes == null) hitSoundBytes = loadSoundResource("/assets/hit.wav");
            if (hitSoundBytes == null) hitSoundBytes = loadSoundResource("hit.wav");
            
            pointSoundBytes = loadSoundResource("assets/point.wav");
            if (pointSoundBytes == null) pointSoundBytes = loadSoundResource("/assets/point.wav");
            if (pointSoundBytes == null) pointSoundBytes = loadSoundResource("point.wav");
            
            wingSoundBytes = loadSoundResource("assets/wing.wav");
            if (wingSoundBytes == null) wingSoundBytes = loadSoundResource("/assets/wing.wav");
            if (wingSoundBytes == null) wingSoundBytes = loadSoundResource("wing.wav");
            
            // Debug: print what loaded successfully
            System.out.println("Images loaded: " + 
                (birdMidflap != null) + " " + 
                (pipeGreen != null) + " " + 
                (backgroundDay != null));
            System.out.println("Sounds loaded: " + 
                (hitSoundBytes != null) + " " + 
                (pointSoundBytes != null) + " " + 
                (wingSoundBytes != null));
            
        } catch (Exception e) {
            System.err.println("Error loading resources: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private BufferedImage loadImageResource(String path) {
        try {
            InputStream is = null;
            
            // Try classloader first (works inside JAR)
            ClassLoader cl = getClass().getClassLoader();
            if (cl != null) {
                is = cl.getResourceAsStream(path);
            }
            
            // Try without classloader
            if (is == null) {
                is = getClass().getResourceAsStream(path);
            }
            
            if (is == null) {
                return null;
            }
            
            BufferedImage source = ImageIO.read(is);
            is.close();
            
            if (source == null) return null;
            
            BufferedImage optimized = new BufferedImage(
                source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = optimized.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, null);
            g.dispose();
            return optimized;
        } catch (Exception e) {
            return null;
        }
    }
    
    private byte[] loadSoundResource(String path) {
        try {
            InputStream is = null;
            
            // Try classloader first
            ClassLoader cl = getClass().getClassLoader();
            if (cl != null) {
                is = cl.getResourceAsStream(path);
            }
            
            // Try without classloader
            if (is == null) {
                is = getClass().getResourceAsStream(path);
            }
            
            if (is == null) {
                return null;
            }
            
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] data = new byte[1024];
            int nRead;
            while ((nRead = is.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            buffer.flush();
            is.close();
            return buffer.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }
    
    private void playSound(byte[] soundBytes) {
        if (soundBytes == null) return;
        try {
            AudioInputStream audioIn = AudioSystem.getAudioInputStream(
                new ByteArrayInputStream(soundBytes));
            final Clip clip = AudioSystem.getClip();
            clip.open(audioIn);
            clip.addLineListener(new LineListener() {
                @Override
                public void update(LineEvent event) {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close();
                    }
                }
            });
            clip.start();
        } catch (Exception e) {
            // Silent fail for sound
        }
    }
    
    private void loadHighscore() {
        File highscoreFile = new File(System.getProperty("user.home"), ".flappybird_highscore");
        if (highscoreFile.exists()) {
            try {
                highscore = Integer.parseInt(new String(Files.readAllBytes(highscoreFile.toPath())).trim());
            } catch (Exception e) {
                highscore = 0;
            }
        }
    }
    
    private void saveHighscore() {
        try {
            File highscoreFile = new File(System.getProperty("user.home"), ".flappybird_highscore");
            Files.write(highscoreFile.toPath(), String.valueOf(highscore).getBytes());
        } catch (IOException e) {
            // Silent fail
        }
    }
    
    private void resetPipes() {
        p1x = WIDTH + 50;
        p1y = 50 + random.nextInt(GROUND_Y - PIPE_GAP - 100);
        p3x = WIDTH + 250;
        p3y = 50 + random.nextInt(GROUND_Y - PIPE_GAP - 100);
    }
    
    private void gameover() {
        playSound(hitSoundBytes);
        gameon = false;
        score = 0;
        velocity = 0;
        by = HEIGHT/2.0;
        resetPipes();
    }
    
    private void start() {
        gameon = true;
        score = 0;
        velocity = 0;
        by = HEIGHT/2.0;
        resetPipes();
    }
    
    private void update() {
        if (!gameon) return;
        
        velocity += gravity;
        by += velocity;
        
        if (by < 0) {
            by = 0;
            velocity = 0;
        }
        if (by + BIRD_SIZE > GROUND_Y) {
            gameover();
            return;
        }
        
        p1x -= 2;
        p3x -= 2;
        
        if (checkCollision(p1x, p1y) || checkCollision(p3x, p3y)) {
            gameover();
            return;
        }
        
        if (p1x + PIPE_WIDTH < 0) {
            p1x = WIDTH + 20;
            p1y = 50 + random.nextInt(GROUND_Y - PIPE_GAP - 100);
            score++;
            updateHighscore();
            playSound(pointSoundBytes);
        }
        if (p3x + PIPE_WIDTH < 0) {
            p3x = WIDTH + 20;
            p3y = 50 + random.nextInt(GROUND_Y - PIPE_GAP - 100);
            score++;
            updateHighscore();
            playSound(pointSoundBytes);
        }
        
        flapanim = (flapanim + 1) % 12;
    }
    
    private boolean checkCollision(int pipeX, int pipeY) {
        int birdLeft = BIRD_X;
        int birdRight = BIRD_X + BIRD_SIZE;
        int birdTop = (int)by;
        int birdBottom = (int)by + BIRD_SIZE;
        
        if (birdRight < pipeX || birdLeft > pipeX + PIPE_WIDTH) {
            return false;
        }
        
        if (birdTop < pipeY) {
            return true;
        }
        
        if (birdBottom > pipeY + PIPE_GAP) {
            return true;
        }
        
        return false;
    }
    
    private void updateHighscore() {
        if (score > highscore) {
            highscore = score;
            saveHighscore();
        }
    }
    
    private void jump() {
        if (gameon) {
            playSound(wingSoundBytes);
            velocity = jumpStrength;
        }
    }
    
    @Override
    public void actionPerformed(ActionEvent e) {
        update();
        repaint();
    }
    
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        
        Graphics2D g2d = offscreen.createGraphics();
        
        if (backgroundDay != null) {
            g2d.drawImage(backgroundDay, 0, 0, WIDTH, HEIGHT, null);
        } else {
            GradientPaint gp = new GradientPaint(0, 0, new Color(135, 206, 235), 0, HEIGHT, new Color(176, 224, 230));
            g2d.setPaint(gp);
            g2d.fillRect(0, 0, WIDTH, HEIGHT);
        }
        
        if (gameon) {
            drawPipe(g2d, p1x, p1y);
            drawPipe(g2d, p3x, p3y);
            
            if (base != null) {
                for (int x = 0; x < WIDTH; x += base.getWidth()) {
                    g2d.drawImage(base, x, GROUND_Y, null);
                }
            } else {
                g2d.setColor(new Color(222, 216, 149));
                g2d.fillRect(0, GROUND_Y, WIDTH, HEIGHT - GROUND_Y);
                g2d.setColor(new Color(130, 190, 100));
                g2d.fillRect(0, GROUND_Y, WIDTH, 5);
            }
            
            BufferedImage birdImg = birdMidflap;
            if (flapanim < 3) {
                birdImg = birdUpflap;
            } else if (flapanim < 6) {
                birdImg = birdMidflap;
            } else if (flapanim < 9) {
                birdImg = birdDownflap;
            }
            
            if (birdImg != null) {
                g2d.drawImage(birdImg, BIRD_X, (int)by, null);
            } else {
                g2d.setColor(Color.YELLOW);
                g2d.fillOval(BIRD_X, (int)by, BIRD_SIZE, BIRD_SIZE);
            }
            
            g2d.setColor(Color.WHITE);
            g2d.setFont(gameFont);
            g2d.drawString(String.valueOf(score), WIDTH/2 - 10, 60);
            g2d.drawString("HI:" + highscore, WIDTH/2 - 20, 80);
            
        } else {
            if (mainmenu != null) {
                g2d.drawImage(mainmenu, 0, 0, WIDTH, HEIGHT, null);
            }
            g2d.setColor(Color.WHITE);
            g2d.setFont(gameFont.deriveFont(20f));
            g2d.drawString("Click or Space to Start", WIDTH/2 - 100, HEIGHT/2 + 50);
        }
        
        g2d.dispose();
        g.drawImage(offscreen, 0, 0, null);
    }
    
    private void drawPipe(Graphics2D g2d, int x, int gapStartY) {
        if (pipeGreen != null && pipeGreen2 != null) {
            g2d.drawImage(pipeGreen2, 
                x, 0, x + PIPE_WIDTH, gapStartY,
                0, pipeGreen2.getHeight() - gapStartY, PIPE_WIDTH, pipeGreen2.getHeight(),
                null);
            
            int bottomPipeTop = gapStartY + PIPE_GAP;
            int bottomPipeHeight = GROUND_Y - bottomPipeTop;
            g2d.drawImage(pipeGreen,
                x, bottomPipeTop, x + PIPE_WIDTH, GROUND_Y,
                0, 0, PIPE_WIDTH, bottomPipeHeight,
                null);
        }
    }
    
    @Override
    public void mousePressed(MouseEvent e) {
        if (gameon) {
            jump();
        } else {
            start();
        }
    }
    
    @Override
    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_SPACE) {
            if (gameon) {
                jump();
            } else {
                start();
            }
        }
    }
    
    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}
    @Override public void keyReleased(KeyEvent e) {}
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JFrame frame = new JFrame("Flappy Bird");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setResizable(false);
                
                FlappyBird game = new FlappyBird();
                frame.add(game);
                frame.pack();
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
            }
        });
    }
}