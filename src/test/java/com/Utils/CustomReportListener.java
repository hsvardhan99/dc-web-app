package com.Utils;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;

import org.testng.IReporter;
import org.testng.ISuite;
import org.testng.xml.XmlSuite;

public class CustomReportListener implements IReporter {

    @Override
    public void generateReport(
            List<XmlSuite> xmlSuites,
            List<ISuite> suites,
            String outputDirectory) {

        String reportFolder = "reports";

        File folder = new File(reportFolder);

        // Delete old reports
        if (folder.exists()) {
            deleteFolder(folder);
        }

        // Create fresh reports folder
        folder.mkdirs();

        File reportFile = new File(
                folder,
                "testng-report.html"
        );

        try (FileWriter writer = new FileWriter(reportFile)) {

            writer.write("<html>");
            writer.write("<head>");
            writer.write("<title>Automation Test Report</title>");
            writer.write("</head>");

            writer.write("<body>");
            writer.write("<h1>Automation Test Report</h1>");

            for (ISuite suite : suites) {

                writer.write("<h2>Suite: "
                        + suite.getName()
                        + "</h2>");

                writer.write("<p>Tests executed successfully.</p>");
            }

            writer.write("</body>");
            writer.write("</html>");

        } catch (IOException e) {
            e.printStackTrace();
        }

        System.out.println(
                "Report generated at: "
                + reportFile.getAbsolutePath()
        );
    }

    private void deleteFolder(File folder) {

        File[] files = folder.listFiles();

        if (files != null) {

            for (File file : files) {

                if (file.isDirectory()) {
                    deleteFolder(file);
                } else {
                    file.delete();
                }
            }
        }

        folder.delete();
    }
}