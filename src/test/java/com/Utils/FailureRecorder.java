package com.Utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.events.WebDriverListener;

/*
 * Screenshots and a step-by-step recording for failed tests.
 *
 * While a test runs, this keeps a picture of the browser after every
 * page opened, click and text typed (only the last MAX_FRAMES).
 * When the test fails, saveFailure() writes:
 *
 *   test-output/failures/<test>_<time>.png   the browser when it failed
 *   test-output/failures/<test>_<time>.gif   the last steps, replayed
 *
 * Turn the recording off with  recordFailures=false  in config.properties
 * (the screenshot on failure is always taken).
 */
public class FailureRecorder implements WebDriverListener {

    public static final String FOLDER = "test-output/failures";

    private static final int MAX_FRAMES = 30;      // steps kept in the recording
    private static final int FRAME_DELAY_MS = 900; // time each step is shown
    private static final int GIF_WIDTH = 960;      // recording width in pixels

    private final WebDriver driver;
    private final boolean recording;
    private final Deque<byte[]> frames = new ArrayDeque<>();

    public FailureRecorder(WebDriver driver) {

        this.driver = driver;

        this.recording = !"false".equalsIgnoreCase(
                ConfigReader.getProperty("recordFailures", "true"));
    }

    // ============================================================
    // RECORD EACH STEP
    // ============================================================

    @Override
    public void afterGet(WebDriver driver, String url) {
        capture();
    }

    @Override
    public void afterClick(WebElement element) {
        capture();
    }

    @Override
    public void afterSendKeys(WebElement element, CharSequence... keysToSend) {
        capture();
    }

    private void capture() {

        if (!recording) {
            return;
        }

        try {

            frames.addLast(((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));

            if (frames.size() > MAX_FRAMES) {
                frames.removeFirst();
            }

        } catch (Exception e) {
            // A step that cannot be pictured (for example during an alert) is skipped
        }
    }

    // ============================================================
    // SAVE ON FAILURE
    // ============================================================

    /*
     * Saves the screenshot and the recording.
     * Returns the two file names, relative to test-output/
     * (the recording is null when it is turned off or empty).
     */
    public String[] saveFailure(String testName) {

        String time = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS").format(new Date());
        String base = testName + "_" + time;

        new File(FOLDER).mkdirs();

        String screenshot = null;
        String recordingFile = null;

        try {

            byte[] last = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);

            Files.write(new File(FOLDER, base + ".png").toPath(), last);
            screenshot = "failures/" + base + ".png";

            // The failure itself is the last frame of the recording
            frames.addLast(last);

        } catch (Exception e) {
            System.out.println("Could not take a screenshot: " + e.getMessage());
        }

        if (recording && !frames.isEmpty()) {

            try {

                writeGif(new File(FOLDER, base + ".gif"));
                recordingFile = "failures/" + base + ".gif";

            } catch (Exception e) {
                System.out.println("Could not save the recording: " + e.getMessage());
            }
        }

        frames.clear();

        if (screenshot != null) {
            System.out.println("Failure screenshot: " + new File("test-output", screenshot).getAbsolutePath());
        }

        if (recordingFile != null) {
            System.out.println("Failure recording:  " + new File("test-output", recordingFile).getAbsolutePath());
        }

        return new String[] {screenshot, recordingFile};
    }

    // ============================================================
    // ANIMATED GIF (plain Java, no extra library)
    // ============================================================

    private void writeGif(File file) throws IOException {

        ImageWriter writer = ImageIO.getImageWritersBySuffix("gif").next();

        try (ImageOutputStream out = ImageIO.createImageOutputStream(file)) {

            writer.setOutput(out);
            writer.prepareWriteSequence(null);

            boolean first = true;

            for (byte[] frame : frames) {

                BufferedImage image = shrink(ImageIO.read(new ByteArrayInputStream(frame)));

                IIOMetadata metadata = frameMetadata(writer, image, first);

                writer.writeToSequence(new IIOImage(image, null, metadata), null);

                first = false;
            }

            writer.endWriteSequence();

        } finally {

            writer.dispose();
        }
    }

    private BufferedImage shrink(BufferedImage source) {

        int width = Math.min(GIF_WIDTH, source.getWidth());
        int height = source.getHeight() * width / source.getWidth();

        BufferedImage small = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);

        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();

        return small;
    }

    // Sets how long each frame shows, and makes the GIF loop forever
    private IIOMetadata frameMetadata(ImageWriter writer, BufferedImage image, boolean first)
            throws IOException {

        ImageWriteParam param = writer.getDefaultWriteParam();

        IIOMetadata metadata = writer.getDefaultImageMetadata(
                ImageTypeSpecifier.createFromRenderedImage(image), param);

        String format = metadata.getNativeMetadataFormatName();

        IIOMetadataNode root = (IIOMetadataNode) metadata.getAsTree(format);

        IIOMetadataNode control = child(root, "GraphicControlExtension");
        control.setAttribute("disposalMethod", "none");
        control.setAttribute("userInputFlag", "FALSE");
        control.setAttribute("transparentColorFlag", "FALSE");
        control.setAttribute("delayTime", String.valueOf(FRAME_DELAY_MS / 10));
        control.setAttribute("transparentColorIndex", "0");

        if (first) {

            IIOMetadataNode apps = child(root, "ApplicationExtensions");
            IIOMetadataNode loop = new IIOMetadataNode("ApplicationExtension");
            loop.setAttribute("applicationID", "NETSCAPE");
            loop.setAttribute("authenticationCode", "2.0");
            loop.setUserObject(new byte[] {1, 0, 0}); // loop forever
            apps.appendChild(loop);
        }

        metadata.setFromTree(format, root);

        return metadata;
    }

    private IIOMetadataNode child(IIOMetadataNode root, String name) {

        for (int i = 0; i < root.getLength(); i++) {

            if (root.item(i).getNodeName().equalsIgnoreCase(name)) {
                return (IIOMetadataNode) root.item(i);
            }
        }

        IIOMetadataNode node = new IIOMetadataNode(name);
        root.appendChild(node);
        return node;
    }
}
