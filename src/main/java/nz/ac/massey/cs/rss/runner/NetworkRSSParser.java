package nz.ac.massey.cs.rss.runner;

import nz.ac.massey.cs.sdc.parsers.Rss;
import nz.ac.massey.cs.sdc.parsers.RssChannel;
import nz.ac.massey.cs.sdc.parsers.RssItem;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBElement;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Unmarshaller;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.util.List;

/**
 * Network-based RSS Parser for SINA News Feed
 * Target RSS URL: http://rss.sina.com.cn/news/marquee/ddt.xml
 * Features: Direct network fetching, SINA-specific format adaptation, missing field handling
 */
public class NetworkRSSParser {

    // Fixed SINA RSS feed URL (as required by the task)
    private static final String SINA_RSS_URL = "http://rss.sina.com.cn/news/marquee/ddt.xml";
    // Network timeout settings (5 seconds) to prevent hanging
    private static final int CONNECT_TIMEOUT = 5000;
    private static final int READ_TIMEOUT = 5000;

    public static void main(String[] args) {
        System.out.println("Initiating SINA RSS Feed Parsing from Network...");
        System.out.println("Target RSS URL: " + SINA_RSS_URL + "\n");

        try {
            // Step 1: Create URL object and open network connection
            URL rssUrl = new URL(SINA_RSS_URL);
            URLConnection connection = rssUrl.openConnection();

            // Configure timeout to avoid infinite waiting on poor network
            connection.setConnectTimeout(CONNECT_TIMEOUT);
            connection.setReadTimeout(READ_TIMEOUT);

            // Step 2: Get input stream from network (auto-closed via try-with-resources)
            try (InputStream networkStream = connection.getInputStream()) {

                // Step 3: Initialize JAXB context with generated entity package
                JAXBContext jaxbContext = JAXBContext.newInstance("nz.ac.massey.cs.sdc.parsers");
                Unmarshaller unmarshaller = jaxbContext.createUnmarshaller();

                // Step 4: Unmarshal network stream directly to Rss object (avoids ClassCastException)
                Rss rssFeed = (Rss) unmarshaller.unmarshal(networkStream);

                // Step 5: Extract core channel node from RSS feed
                RssChannel rssChannel = rssFeed.getChannel();
                if (rssChannel == null) {
                    System.err.println("Error: <channel> node not detected in SINA RSS feed.");
                    return;
                }

                // Step 6: Print formatted channel information
                printChannelDetails(rssChannel);

                // Step 7: Extract all news items from the channel
                List<RssItem> rssItems = rssChannel.getItem();
                if (rssItems == null || rssItems.isEmpty()) {
                    System.out.println("Info: No news items found in the SINA RSS feed.");
                    return;
                }

                // Step 8: Print detailed information for each news item
                printAllNewsItems(rssItems);

            } catch (IOException e) {
                System.err.println("\nNetwork Error: Failed to retrieve data from SINA RSS URL - " + e.getMessage());
                System.err.println("Troubleshooting tips: Check network connection or proxy settings.");
                e.printStackTrace();
            }

        } catch (JAXBException e) {
            System.err.println("\nJAXB Parsing Error: SINA RSS format does not match expected structure - " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("\nUnexpected Error during network RSS parsing - " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Prints formatted details of the RSS channel (adapts to SINA's metadata)
     * @param channel Parsed RssChannel object from the network feed
     */
    private static void printChannelDetails(RssChannel channel) {
        String title = extractChannelProperty(channel, "title");
        String description = extractChannelProperty(channel, "description");
        String link = extractChannelProperty(channel, "link");
        String language = extractChannelProperty(channel, "language");
        String copyright = extractChannelProperty(channel, "copyright");

        System.out.println("==================================");
        System.out.println("        SINA RSS Channel Details");
        System.out.println("==================================");
        System.out.println("Channel Title:    " + title);
        System.out.println("Description:      " + description);
        System.out.println("Channel Link:     " + link);
        System.out.println("Language:         " + (language.isEmpty() ? "Chinese (Default)" : language));
        System.out.println("Copyright:        " + (copyright.isEmpty() ? "SINA Corporation" : copyright));
        System.out.println("==================================\n");
    }

    /**
     * Prints detailed information for all news items (handles missing pubDate in SINA feed)
     * @param items List of RssItem objects parsed from the network
     */
    private static void printAllNewsItems(List<RssItem> items) {
        System.out.println("【SINA Network RSS News Items】 (Total Count: " + items.size() + ")");
        System.out.println("--------------------------------------------------------------------\n");

        for (int i = 0; i < items.size(); i++) {
            RssItem currentItem = items.get(i);
            String itemTitle = extractItemProperty(currentItem, "title");
            String itemDesc = extractItemProperty(currentItem, "description");
            String itemLink = extractItemProperty(currentItem, "link");
            String itemPubDate = extractItemProperty(currentItem, "pubDate");
            String itemSource = extractItemProperty(currentItem, "source");

            System.out.println("Item " + (i + 1) + ":");
            System.out.println("Title:           " + itemTitle);
            System.out.println("Description:     " + itemDesc);
            System.out.println("Link:            " + itemLink);
            System.out.println("Source:          " + (itemSource.isEmpty() ? "SINA News" : itemSource));
            // Fix: Display clear message when pubDate is missing (SINA feed-specific)
            System.out.println("Publication Date:" + (itemPubDate.isEmpty() ? " Not provided by SINA feed" : " " + itemPubDate));
            System.out.println("--------------------------------------------------------------------\n");
        }
    }

    /**
     * Extracts a specific property from RssChannel (reusable logic)
     * @param channel Target RssChannel object
     * @param propertyName Name of the property to extract (e.g., "title", "copyright")
     * @return Extracted property value (empty string if not found)
     */
    private static String extractChannelProperty(RssChannel channel, String propertyName) {
        List<Object> channelProperties = channel.getTitleOrLinkOrDescription();
        return extractGenericProperty(channelProperties, propertyName);
    }

    /**
     * Extracts a specific property from RssItem (reusable logic)
     * @param item Target RssItem object
     * @param propertyName Name of the property to extract (e.g., "link", "pubDate")
     * @return Extracted property value (empty string if not found)
     */
    private static String extractItemProperty(RssItem item, String propertyName) {
        List<Object> itemProperties = item.getTitleOrDescriptionOrLink();
        return extractGenericProperty(itemProperties, propertyName);
    }

    /**
     * Universal property extraction method (adapts to SINA's mixed node types)
     * Handles both JAXBElement-wrapped nodes and plain text nodes in SINA's RSS feed
     * @param properties List of properties from RssChannel or RssItem
     * @param tagName XML tag name of the target property
     * @return Extracted value (empty string if property not found)
     */
    private static String extractGenericProperty(List<Object> properties, String tagName) {
        if (properties == null) return "";

        for (Object property : properties) {
            // Case 1: Property is wrapped in JAXBElement (standard RSS structure)
            if (property instanceof JAXBElement) {
                JAXBElement<?> jaxbElement = (JAXBElement<?>) property;
                if (jaxbElement.getName().getLocalPart().equals(tagName)) {
                    Object value = jaxbElement.getValue();
                    return value != null ? value.toString().trim() : "";
                }
            }
            // Case 2: Property is a plain text node (SINA-specific format)
            else if (property instanceof String && ("title".equals(tagName) || "description".equals(tagName))) {
                return property.toString().trim();
            }
        }
        // Return empty string if property is not found
        return "";
    }
}