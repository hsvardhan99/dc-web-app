package com.Utils;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.imageio.ImageIO;

/*
 * Small Salesforce-themed files the tests upload (post photos, profile
 * photo, travel ticket). They are made when first needed, so nothing
 * has to be kept in the project.
 */
public class TestFiles {

    // Text used in posts and comments, so each test talks about the same thing
    public static final String[] SALESFORCE_POSTS = {
            "Salesforce Agentforce: AI agents in Sales Cloud and Service Cloud cut case handling time.",
            "Salesforce Data Cloud unifies customer data in real time for every team.",
            "Einstein Copilot in Salesforce drafts emails and summarises opportunities in seconds.",
            "Salesforce Flow automates approvals without code - great for RevOps teams."
    };

    public static final String[] SALESFORCE_COMMENTS = {
            "Agentforce + Data Cloud looks great for lead scoring.",
            "Agreed - Einstein Copilot saved our support team hours.",
            "Flow orchestration plus Slack approvals is a big time saver."
    };

    private static final Path FOLDER =
            Paths.get(System.getProperty("user.dir"), "test-output", "test-files");

    // A 1200 x 630 PNG with the given title on Salesforce blue
    public static Path salesforceImage(String name, String title) {

        Path file = FOLDER.resolve(name + ".png");

        if (Files.exists(file)) {
            return file;
        }

        System.setProperty("java.awt.headless", "true");

        BufferedImage image = new BufferedImage(1200, 630, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();

        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(0, 161, 224));
        g.fillRect(0, 0, 1200, 630);

        g.setColor(Color.WHITE);
        g.fillOval(80, 150, 330, 220);
        g.fillOval(230, 110, 300, 230);
        g.fillOval(360, 160, 280, 200);

        g.setColor(new Color(0, 161, 224));
        g.setFont(new Font("SansSerif", Font.BOLD, 64));
        g.drawString("salesforce", 150, 285);

        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 52));
        g.drawString(title, 80, 480);

        g.setFont(new Font("SansSerif", Font.PLAIN, 30));
        g.drawString("[Automation test] - Dreamcast event app", 80, 560);

        g.dispose();

        try {
            Files.createDirectories(FOLDER);
            ImageIO.write(image, "png", file.toFile());
        } catch (IOException e) {
            throw new RuntimeException("Could not create the test image " + file, e);
        }

        return file;
    }

    // A one-page PDF with a few lines of Salesforce text
    public static Path salesforcePdf(String name, String... lines) {

        Path file = FOLDER.resolve(name + ".pdf");

        if (Files.exists(file)) {
            return file;
        }

        StringBuilder text = new StringBuilder("BT /F1 20 Tf 60 760 Td 26 TL\n");

        for (String line : lines) {
            text.append("(").append(line.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")).append(") Tj T*\n");
        }

        text.append("ET");

        String[] objects = {
                "<< /Type /Catalog /Pages 2 0 R >>",
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>",
                "<< /Length " + text.length() + " >>\nstream\n" + text + "\nendstream",
                "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>"
        };

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        int[] offsets = new int[objects.length];

        for (int i = 0; i < objects.length; i++) {
            offsets[i] = pdf.length();
            pdf.append(i + 1).append(" 0 obj\n").append(objects[i]).append("\nendobj\n");
        }

        int xref = pdf.length();

        pdf.append("xref\n0 ").append(objects.length + 1).append("\n0000000000 65535 f \n");

        for (int offset : offsets) {
            pdf.append(String.format("%010d 00000 n \n", offset));
        }

        pdf.append("trailer\n<< /Size ").append(objects.length + 1).append(" /Root 1 0 R >>\nstartxref\n")
                .append(xref).append("\n%%EOF\n");

        try {
            Files.createDirectories(FOLDER);
            Files.writeString(file, pdf, StandardCharsets.ISO_8859_1);
        } catch (IOException e) {
            throw new RuntimeException("Could not create the test PDF " + file, e);
        }

        return file;
    }
}
