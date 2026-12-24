package com.agentsflex.doc.extractor.impl;

import com.agentsflex.doc.source.ByteArrayDocumentSource;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HtmlExtractorTest {

    @Test
    public void shouldExtractStandardMarkdownTable() throws Exception {
        String html = "<html><body><table>"
            + "<tr><th>Name</th><th>Notes</th></tr>"
            + "<tr><td>Alice</td><td>A|B<br>C</td></tr>"
            + "</table></body></html>";

        String text = new HtmlExtractor().extractText(new ByteArrayDocumentSource(
            html.getBytes(StandardCharsets.UTF_8), "table.html", "text/html"));

        assertTrue(text.contains("| Name | Notes |"));
        assertTrue(text.contains("| --- | --- |"));
        assertTrue(text.contains("| Alice | A\\|B C |"));
        assertFalse(text.contains("[Table Start]"));
    }

    @Test
    public void shouldKeepContentWhoseClassOnlyContainsShortNoiseKeyword() throws Exception {
        String text = extract("<h2 class=\"wp-block-heading\">Install</h2>"
            + "<div class=\"card shadow-md\"><p>Run the installer.</p></div>"
            + "<div id=\"download\"><p>Get the archive.</p></div>"
            + "<div class=\"advanced-options\"><p>Set the port.</p></div>"
            + "<div class=\"photo-caption\"><p>The main window.</p></div>"
            + "<div data-testid=\"article-heading\"><p>Release notes</p></div>");

        assertTrue(text, text.contains("## Install"));
        assertTrue(text, text.contains("Run the installer."));
        assertTrue(text, text.contains("Get the archive."));
        assertTrue(text, text.contains("Set the port."));
        assertTrue(text, text.contains("The main window."));
        assertTrue(text, text.contains("Release notes"));
    }

    @Test
    public void shouldStillRemoveShortNoiseKeywords() throws Exception {
        String text = extract("<p>Article</p>"
            + "<div class=\"ad\">noise-1</div>"
            + "<div class=\"top-ads\">noise-2</div>"
            + "<div class=\"ad_box\">noise-3</div>"
            + "<div id=\"leftAd\">noise-4</div>"
            + "<div class=\"adv1\">noise-5</div>"
            + "<div class=\"hotNews\">noise-6</div>"
            + "<ins class=\"adsbygoogle\">noise-7</ins>"
            + "<div data-testid=\"ad-slot\">noise-8</div>"
            + "<div data-testid=\"bannerAd\">noise-9</div>"
            + "<div class=\"site-header\">noise-10</div>"
            + "<div data-testid=\"page-header\">noise-11</div>"
            + "<div class=\"adverts\">noise-12</div>"
            + "<div data-testid=\"advertisement\">noise-13</div>"
            + "<div class=\"adslot\">noise-14</div>"
            + "<div id=\"ADContainer\">noise-15</div>");

        assertTrue(text, text.contains("Article"));
        assertFalse(text, text.contains("noise"));
    }

    private static String extract(String body) throws Exception {
        String html = "<html><body>" + body + "</body></html>";
        return new HtmlExtractor().extractText(new ByteArrayDocumentSource(
            html.getBytes(StandardCharsets.UTF_8), "page.html", "text/html"));
    }
}
