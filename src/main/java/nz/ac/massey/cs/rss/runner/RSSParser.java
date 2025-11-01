package nz.ac.massey.cs.rss.runner;

import nz.ac.massey.cs.sdc.parsers.Rss;
import nz.ac.massey.cs.sdc.parsers.RssChannel;
import nz.ac.massey.cs.sdc.parsers.RssItem;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBElement;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Unmarshaller;
import java.io.File;
import java.util.List;

/**
 * RSS Parser: Reads media-technology.xml, parses RSS 2.0 content, and outputs formatted results
 */
public class RSSParser {

    public static void main(String[] args) {
        // Define RSS file path (project root directory, same level as pom.xml)
        String rssFilePath = "media-technology.xml";
        File rssFile = new File(rssFilePath);

        // Validate file existence
        if (!rssFile.exists()) {
            System.err.println("Error: RSS file not found! Please check the path. Current path: " + rssFile.getAbsolutePath());
            return;
        }

        try {
            // Initialize JAXB context with generated entity package
            JAXBContext jaxbContext = JAXBContext.newInstance("nz.ac.massey.cs.sdc.parsers");
            Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();

            // Parse XML directly to Rss object (core fix for ClassCastException)
            Rss rss = (Rss) unmarshaller.unmarshal(rssFile);

            // Get channel node (core part of RSS feed)
            RssChannel channel = rss.getChannel();
            if (channel == null) {
                System.err.println("Error: <channel> node not found in XML file.");
                return;
            }

            // Print channel information
            printChannelInfo(channel);

            // Get all RSS items
            List<RssItem> items = channel.getItem();
            if (items == null || items.isEmpty()) {
                System.out.println("No items found in the RSS feed.");
                return;
            }

            // Print all item details
            printAllItems(items);

        } catch (JAXBException e) {
            System.err.println("JAXB Parsing Error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Unknown Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Prints basic channel information (title, description, link)
     */
    private static void printChannelInfo(RssChannel channel) {
        String title = getChannelProperty(channel, "title");
        String description = getChannelProperty(channel, "description");
        String link = getChannelProperty(channel, "link");

        System.out.println("==================================");
        System.out.println("        RSS Channel Information");

        System.out.println("Channel Title: " + title);
        System.out.println("Channel Description: " + description);
        System.out.println("Channel Link: " + link);
        System.out.println("==================================\n");
    }

    /**
     * Prints details of all RSS items
     */
    private static void printAllItems(List<RssItem> items) {
        System.out.println("【RSS Items】 (Total: " + items.size() + ")");
        System.out.println("--------------------------------------------------------------------\n");

        for (int i = 0; i < items.size(); i++) {
            RssItem item = items.get(i);
            String title = getItemProperty(item, "title");
            String description = getItemProperty(item, "description");
            String link = getItemProperty(item, "link");
            String pubDate = getItemProperty(item, "pubDate");

            System.out.println("Item " + (i + 1) + ":");
            System.out.println("Title: " + title);
            System.out.println("Description: " + description);
            System.out.println("Link: " + link);
            System.out.println("Publication Date: " + pubDate);
            System.out.println("--------------------------------------------------------------------\n");
        }
    }

    /**
     * Extracts specific property from RssChannel (e.g., title, description)
     */
    private static String getChannelProperty(RssChannel channel, String propertyName) {
        List<Object> properties = channel.getTitleOrLinkOrDescription();
        return extractProperty(properties, propertyName);
    }

    /**
     * Extracts specific property from RssItem (e.g., title, pubDate)
     */
    private static String getItemProperty(RssItem item, String propertyName) {
        List<Object> properties = item.getTitleOrDescriptionOrLink();
        return extractProperty(properties, propertyName);
    }

    /**
     * Universal method to extract property value by XML tag name
     */
    private static String extractProperty(List<Object> properties, String tagName) {
        for (Object prop : properties) {
            if (prop instanceof JAXBElement) {
                JAXBElement<?> element = (JAXBElement<?>) prop;
                if (element.getName().getLocalPart().equals(tagName)) {
                    Object value = element.getValue();
                    return value != null ? value.toString().trim() : "N/A";
                }
            }
        }
        return "N/A"; // Not available
    }
}