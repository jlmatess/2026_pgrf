import objectdata.*;
import rasterdata.RasterBI;
import rasterops.LineRasterizer;
import rasterops.LineRasterizerTrivial;
import rasterops.Renderer;
import transforms.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class Canvas {

    private final JFrame frame;
    private final JPanel panel;
    private final RasterBI image;

    private final LineRasterizer lineRasterizer = new LineRasterizerTrivial();
    private final Renderer renderer = new Renderer();

    // Tělesa (3 skupiny + kubika)
    private final List<SceneObject> solids = new ArrayList<>();
    private final List<Integer> defaultColors = new ArrayList<>();
    private final List<String> solidNames = List.of(
            "Pyramida (1. sk.)",
            "Kužel (2. sk.)",
            "Torus (3. sk.)",
            "Kubika (křivka)"
    );
    private int activeSolidIndex = 0;

    // Osy X, Y, Z
    private final Axis axisX = new Axis(3, 0, 0);
    private final Axis axisY = new Axis(0, 3, 0);
    private final Axis axisZ = new Axis(0, 0, 3);

    // Kubika
    private int cubicType = 0; // 0 = Bézier, 1 = Ferguson, 2 = Coons
    private int cubicSteps = 20; // Bonus: přesnost vykreslení křivky
    private final Point3D cp1 = new Point3D(-1, -1, 0);
    private final Point3D cp2 = new Point3D(-2, 2, 3);
    private final Point3D cp3 = new Point3D(2, -2, 3);
    private final Point3D cp4 = new Point3D(1, 1, 0);

    // Kamera a projekce
    private Camera camera;
    private boolean isPerspective = true;
    private boolean isGlobalTransform = false; // Lokální vs. globální transformace
    private boolean isAnimating = false;       // Bonus: animace v čase

    private int lastMouseX;
    private int lastMouseY;

    // UI prvky
    private JLabel statusLabel;
    private JButton btnProjection;
    private JButton btnCubic;
    private JButton btnTransformSpace;
    private JButton btnAnimate;

    public Canvas(final int width, final int height) {
        frame = new JFrame();
        frame.setTitle("PGRF1 - Úloha 3 | Matěj Šír");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        image = new RasterBI(width, height);

        initScene();

        panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                image.present(g);
            }
        };
        panel.setPreferredSize(new Dimension(width, height));
        panel.setFocusable(true);

        // Ovládání myší (rozhlížení + výběr tělesa kliknutím)
        MouseAdapter mouseAdapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastMouseX = e.getX();
                lastMouseY = e.getY();
                if (SwingUtilities.isLeftMouseButton(e)) {
                    selectSolidByClick(e.getX(), e.getY());
                }
                panel.requestFocusInWindow();
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    double dx = (e.getX() - lastMouseX) * 0.005;
                    double dy = (e.getY() - lastMouseY) * 0.005;
                    camera = camera.addAzimuth(-dx).addZenith(-dy);
                    lastMouseX = e.getX();
                    lastMouseY = e.getY();
                    redraw();
                }
            }
        };
        panel.addMouseListener(mouseAdapter);
        panel.addMouseMotionListener(mouseAdapter);

        // Ovládání klávesnicí
        panel.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                double camSpeed = 0.3;
                double rotSpeed = 0.08;
                double objMove = 0.25;
                double objRot = 0.1;

                switch (e.getKeyCode()) {
                    // Kamera - pohyb
                    case KeyEvent.VK_W -> camera = camera.forward(camSpeed);
                    case KeyEvent.VK_S -> camera = camera.backward(camSpeed);
                    case KeyEvent.VK_A -> camera = camera.left(camSpeed);
                    case KeyEvent.VK_D -> camera = camera.right(camSpeed);
                    case KeyEvent.VK_Q -> camera = camera.addAzimuth(rotSpeed);
                    case KeyEvent.VK_E -> camera = camera.addAzimuth(-rotSpeed);
                    case KeyEvent.VK_SHIFT -> camera = camera.up(camSpeed);
                    case KeyEvent.VK_CONTROL -> camera = camera.down(camSpeed);

                    // Přepnutí aktivního tělesa
                    case KeyEvent.VK_TAB -> {
                        activeSolidIndex = (activeSolidIndex + 1) % solids.size();
                    }

                    // Posunutí aktivního tělesa (Šipky + R/F)
                    case KeyEvent.VK_LEFT -> applyTransform(new Mat4Transl(-objMove, 0, 0));
                    case KeyEvent.VK_RIGHT -> applyTransform(new Mat4Transl(objMove, 0, 0));
                    case KeyEvent.VK_UP -> applyTransform(new Mat4Transl(0, objMove, 0));
                    case KeyEvent.VK_DOWN -> applyTransform(new Mat4Transl(0, -objMove, 0));
                    case KeyEvent.VK_R -> applyTransform(new Mat4Transl(0, 0, objMove));
                    case KeyEvent.VK_F -> applyTransform(new Mat4Transl(0, 0, -objMove));

                    // Otočení aktivního tělesa (I/K = X, J/L = Y, U/O = Z)
                    case KeyEvent.VK_I -> applyTransform(new Mat4RotX(objRot));
                    case KeyEvent.VK_K -> applyTransform(new Mat4RotX(-objRot));
                    case KeyEvent.VK_J -> applyTransform(new Mat4RotY(objRot));
                    case KeyEvent.VK_L -> applyTransform(new Mat4RotY(-objRot));
                    case KeyEvent.VK_U -> applyTransform(new Mat4RotZ(objRot));
                    case KeyEvent.VK_O -> applyTransform(new Mat4RotZ(-objRot));

                    // Změna měřítka aktivního tělesa (+ / - nebo N / B)
                    case KeyEvent.VK_ADD, KeyEvent.VK_EQUALS, KeyEvent.VK_N -> applyTransform(new Mat4Scale(1.1));
                    case KeyEvent.VK_SUBTRACT, KeyEvent.VK_MINUS, KeyEvent.VK_B -> applyTransform(new Mat4Scale(0.9));

                    // Přepínače funkcí
                    case KeyEvent.VK_P -> toggleProjection();
                    case KeyEvent.VK_C -> toggleCubic();
                    case KeyEvent.VK_V -> {
                        cubicSteps = (cubicSteps == 4) ? 10 : (cubicSteps == 10) ? 25 : (cubicSteps == 25) ? 60 : 4;
                        updateCubicSolid();
                    }
                    case KeyEvent.VK_G -> toggleTransformSpace();
                    case KeyEvent.VK_T -> toggleAnimation();
                }
                redraw();
            }
        });
        panel.setFocusTraversalKeysEnabled(false); // Aby fungovala klávesa TAB

        // Horní ovládací lišta (zarovnaná na šířku 800 px)
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 4));

        btnProjection = new JButton("Projekce: Perspektiva (P)");
        btnProjection.setFocusPainted(false);
        btnProjection.addActionListener(e -> {
            toggleProjection();
            redraw();
            panel.requestFocusInWindow();
        });

        btnCubic = new JButton("Kubika: Bézier (C)");
        btnCubic.setFocusPainted(false);
        btnCubic.addActionListener(e -> {
            toggleCubic();
            redraw();
            panel.requestFocusInWindow();
        });

        btnTransformSpace = new JButton("Režim: Lokální (G)");
        btnTransformSpace.setFocusPainted(false);
        btnTransformSpace.addActionListener(e -> {
            toggleTransformSpace();
            redraw();
            panel.requestFocusInWindow();
        });

        btnAnimate = new JButton("Animace: Vyp (T)");
        btnAnimate.setFocusPainted(false);
        btnAnimate.addActionListener(e -> {
            toggleAnimation();
            panel.requestFocusInWindow();
        });

        JButton btnReset = new JButton("Reset");
        btnReset.setFocusPainted(false);
        btnReset.addActionListener(e -> {
            initScene();
            redraw();
            panel.requestFocusInWindow();
        });

        topBar.add(btnProjection);
        topBar.add(btnCubic);
        topBar.add(btnTransformSpace);
        topBar.add(btnAnimate);
        topBar.add(btnReset);

        // Spodní informační lišta
        JPanel bottomBar = new JPanel(new GridLayout(2, 1));
        statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        JLabel helpLabel = new JLabel(
                "Kamera: WSAD + Shift/Ctrl + QE + Myš | Výběr: Klik / TAB | Posun: Šipky + R/F | Rotace: I/K, J/L, U/O | Měřítko: +/- | Přesnost křivky: V",
                SwingConstants.CENTER
        );
        helpLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        helpLabel.setForeground(Color.DARK_GRAY);

        bottomBar.add(statusLabel);
        bottomBar.add(helpLabel);

        frame.add(topBar, BorderLayout.NORTH);
        frame.add(panel, BorderLayout.CENTER);
        frame.add(bottomBar, BorderLayout.SOUTH);

        frame.pack();
        frame.setVisible(true);
        panel.requestFocusInWindow();

        // Timer pro plynulou animaci v čase
        Timer timer = new Timer(30, e -> {
            if (isAnimating) {
                SceneObject torusObj = solids.get(2);
                Mat4 animatedMat = new Mat4RotZ(0.03).mul(new Mat4RotX(0.02)).mul(torusObj.transformation());
                solids.set(2, new SceneObject(torusObj.solid(), animatedMat, torusObj.color()));
                redraw();
            }
        });
        timer.start();

        redraw();
    }

    private void initScene() {
        solids.clear();
        defaultColors.clear();

        // 1. skupina: Pyramida
        solids.add(new SceneObject(new Pyramid(), new Mat4Transl(-3, 0, 0), 0x00FFFF));
        defaultColors.add(0x00FFFF);

        // 2. skupina: Kužel
        solids.add(new SceneObject(new Cone(24), new Mat4Transl(0, 3, 0), 0xFF00FF));
        defaultColors.add(0xFF00FF);

        // 3. skupina: Torus
        solids.add(new SceneObject(new Torus(1.2, 0.4, 24, 14), new Mat4Transl(3, -1, 1), 0x00FF88));
        defaultColors.add(0x00FF88);

        // 4. objekt: Kubika (samostatně transformovatelná modelovací maticí)
        solids.add(new SceneObject(createActiveCubic(), new Mat4Transl(-3, 0, 0), 0xFF8800));
        defaultColors.add(0xFF8800);

        activeSolidIndex = 0;

        camera = new Camera()
                .withPosition(new Vec3D(6, -6, 5))
                .withAzimuth(Math.PI * 3 / 4)
                .withZenith(-Math.PI / 6);
    }

    private void applyTransform(Mat4 transform) {
        SceneObject current = solids.get(activeSolidIndex);
        Mat4 newModel = isGlobalTransform
                ? current.transformation().mul(transform)
                : transform.mul(current.transformation());
        solids.set(activeSolidIndex, new SceneObject(current.solid(), newModel, current.color()));
    }

    private void selectSolidByClick(int mouseX, int mouseY) {
        Mat4 vp = camera.getViewMatrix().mul(getProjectionMatrix());
        double bestDist = 45.0;
        int bestIndex = -1;

        for (int i = 0; i < solids.size(); i++) {
            SceneObject obj = solids.get(i);
            Mat4 mvp = obj.transformation().mul(vp);
            for (Point3D v : obj.solid().getVertices()) {
                Point3D p = v.mul(mvp);
                if (p.getW() > 0) {
                    var dehomog = p.dehomog();
                    if (dehomog.isPresent()) {
                        Vec3D ndc = dehomog.get();
                        double sx = (ndc.getX() + 1.0) / 2.0 * (image.getWidth() - 1);
                        double sy = (1.0 - ndc.getY()) / 2.0 * (image.getHeight() - 1);
                        double dist = Math.hypot(sx - mouseX, sy - mouseY);
                        if (dist < bestDist) {
                            bestDist = dist;
                            bestIndex = i;
                        }
                    }
                }
            }
        }
        if (bestIndex != -1) {
            activeSolidIndex = bestIndex;
            redraw();
        }
    }

    private Mat4 getProjectionMatrix() {
        double aspect = (double) image.getWidth() / image.getHeight();
        return isPerspective
                ? new Mat4PerspRH(Math.PI / 3, aspect, 0.1, 100)
                : new Mat4OrthoRH(12 * aspect, 12, 0.1, 100);
    }

    private CubicCurve createActiveCubic() {
        Mat4 baseMat = switch (cubicType) {
            case 1 -> Cubic.FERGUSON;
            case 2 -> Cubic.COONS;
            default -> Cubic.BEZIER;
        };
        return new CubicCurve(baseMat, cp1, cp2, cp3, cp4, cubicSteps);
    }

    private void updateCubicSolid() {
        SceneObject cubicObj = solids.get(3);
        solids.set(3, new SceneObject(createActiveCubic(), cubicObj.transformation(), cubicObj.color()));
    }

    private void toggleProjection() {
        isPerspective = !isPerspective;
        btnProjection.setText("Projekce: " + (isPerspective ? "Perspektiva (P)" : "Pravoúhlá (P)"));
    }

    private void toggleCubic() {
        cubicType = (cubicType + 1) % 3;
        String name = switch (cubicType) {
            case 1 -> "Ferguson";
            case 2 -> "Coons";
            default -> "Bézier";
        };
        btnCubic.setText("Kubika: " + name + " (C)");
        updateCubicSolid();
    }

    private void toggleTransformSpace() {
        isGlobalTransform = !isGlobalTransform;
        btnTransformSpace.setText("Režim: " + (isGlobalTransform ? "Globální (G)" : "Lokální (G)"));
    }

    private void toggleAnimation() {
        isAnimating = !isAnimating;
        btnAnimate.setText("Animace: " + (isAnimating ? "Zap (T)" : "Vyp (T)"));
    }

    private void redraw() {
        image.clear(0x111111);

        Scene scene = new Scene();

        // 1. Osy X (Červená), Y (Zelená), Z (Modrá) - bez modelovací transformace
        scene = scene
                .withObject(axisX, new Mat4Identity(), 0xFF0000)
                .withObject(axisY, new Mat4Identity(), 0x00FF00)
                .withObject(axisZ, new Mat4Identity(), 0x0066FF);

        // 2. Tělesa a kubika (aktivní objekt svítí žlutě)
        for (int i = 0; i < solids.size(); i++) {
            SceneObject obj = solids.get(i);
            int color = (i == activeSolidIndex) ? 0xFFFF00 : defaultColors.get(i);
            scene = scene.withObject(obj.solid(), obj.transformation(), color);
        }

        renderer.render(image, scene, camera, getProjectionMatrix(), lineRasterizer);

        String cubicName = switch (cubicType) {
            case 1 -> "Ferguson";
            case 2 -> "Coons";
            default -> "Bézier";
        };
        statusLabel.setText(String.format(
                "Aktivní: %s | Projekce: %s | Režim: %s | Kubika: %s (%d kroků)",
                solidNames.get(activeSolidIndex),
                isPerspective ? "Perspektiva" : "Pravoúhlá",
                isGlobalTransform ? "Globální" : "Lokální",
                cubicName,
                cubicSteps
        ));

        panel.repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Canvas(800, 600));
    }
}