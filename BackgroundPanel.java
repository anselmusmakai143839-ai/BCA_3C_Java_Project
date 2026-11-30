package JAVA_PROJECT;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.net.URL;

public class BackgroundPanel extends JPanel {

    private final Image image;

    public BackgroundPanel() {
        this("");
    }

    public BackgroundPanel(String name) {
        image = load(name);
        setLayout(new BorderLayout());
        setOpaque(true);
    }

    private static Image load(String name) {

        String fileName = new File(name).getName();

        // 1. Mencari gambar di dalam resources/classpath
        URL url = BackgroundPanel.class.getResource("/" + fileName);

        if (url != null) {
            System.out.println("Gambar berhasil ditemukan: " + url);
            return new ImageIcon(url).getImage();
        }

        // 2. Mencari gambar melalui lokasi folder
        String[] paths = {
                name,
                "src/" + fileName,
                fileName,
                "images/" + fileName,
                "src/images/" + fileName,
                "../" + fileName
        };

        for (String path : paths) {

            File file = new File(path);

            if (file.isFile()) {
                System.out.println(
                        "Gambar berhasil ditemukan: "
                                + file.getAbsolutePath()
                );

                return new ImageIcon(
                        file.getAbsolutePath()
                ).getImage();
            }
        }

        // 3. Jika gambar tidak ditemukan
        System.err.println(
                "Gambar " + fileName + " tidak ditemukan!"
        );

        System.err.println(
                "Pastikan bus-station.png berada di folder src."
        );

        return null;
    }

    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        int width = getWidth();
        int height = getHeight();

        if (image == null) {
            g.setColor(new Color(235, 240, 245));
            g.fillRect(0, 0, width, height);
            return;
        }

        int imageWidth = image.getWidth(null);
        int imageHeight = image.getHeight(null);

        if (imageWidth <= 0 || imageHeight <= 0) {
            return;
        }

        // Membuat gambar memenuhi seluruh jendela
        // tanpa mengubah proporsi gambar
        double scale = Math.max(
                (double) width / imageWidth,
                (double) height / imageHeight
        );

        int drawWidth = (int) Math.ceil(imageWidth * scale);
        int drawHeight = (int) Math.ceil(imageHeight * scale);

        int x = (width - drawWidth) / 2;
        int y = (height - drawHeight) / 2;

        Graphics2D g2 = (Graphics2D) g.create();

        // Membuat gambar lebih halus
        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        // Menggambar gambar background
        g2.drawImage(
                image,
                x,
                y,
                drawWidth,
                drawHeight,
                this
        );

        // Lapisan gelap transparan agar tulisan mudah dibaca
        g2.setColor(new Color(0, 0, 0, 40));
        g2.fillRect(0, 0, width, height);

        g2.dispose();
    }
}
