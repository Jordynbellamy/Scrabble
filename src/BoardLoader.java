import java.io.IOException;
import java.io.InputStream;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Reads custom board layouts from XML files in the /boards folder. Each file
 * lists the premium squares as 15 rows of 15 characters (see the comment at
 * the top of each file). The files are loaded from the classpath, so they work
 * both in IntelliJ and inside the jar.
 *
 * @author Kosi Chukwuezi
 */
public final class BoardLoader {

    /** File names (without .xml) of the boards the player can choose from, in order. */
    public static final String[] AVAILABLE_BOARDS = {"standard", "diamond", "cross"};

    private BoardLoader() {
        // utility class, no instances
    }

    /**
     * Loads one of the built-in boards by its file name.
     *
     * @param key the file name without the .xml extension, e.g. "standard"
     * @return the board's layout
     * @throws BoardFormatException if the file is missing or isn't a valid board
     */
    public static BoardLayout load(String key) throws BoardFormatException {
        String path = "/boards/" + key + ".xml";
        try (InputStream in = BoardLoader.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new BoardFormatException("Board file not found: " + path);
            }
            return parse(in);
        } catch (IOException e) {
            throw new BoardFormatException("Could not read " + path + ": " + e.getMessage());
        }
    }

    /**
     * Parses a board from XML. Kept separate from load() so tests can pass in
     * broken XML without needing a file.
     *
     * @param in the XML content
     * @return the board's layout
     * @throws BoardFormatException if the XML or the layout is invalid
     */
    public static BoardLayout parse(InputStream in) throws BoardFormatException {
        Document doc;
        try {
            DocumentBuilder builder = DocumentBuilderFactory.newInstance().newDocumentBuilder();
            builder.setErrorHandler(null); // report errors only through the exception below
            doc = builder.parse(in);
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new BoardFormatException("Board file is not valid XML: " + e.getMessage());
        }

        Element root = doc.getDocumentElement();
        if (!root.getTagName().equals("board")) {
            throw new BoardFormatException("Root element must be <board>");
        }
        String name = root.getAttribute("name").trim();
        if (name.isEmpty()) {
            throw new BoardFormatException("<board> needs a name attribute");
        }

        NodeList rows = root.getElementsByTagName("row");
        if (rows.getLength() != Board.SIZE) {
            throw new BoardFormatException("Expected " + Board.SIZE + " rows, found " + rows.getLength());
        }

        PremiumSquare[][] squares = new PremiumSquare[Board.SIZE][Board.SIZE];
        for (int r = 0; r < Board.SIZE; r++) {
            String row = rows.item(r).getTextContent().trim();
            if (row.length() != Board.SIZE) {
                throw new BoardFormatException("Row " + (r + 1) + " has " + row.length()
                        + " squares, expected " + Board.SIZE);
            }
            for (int c = 0; c < Board.SIZE; c++) {
                try {
                    squares[r][c] = PremiumSquare.fromSymbol(row.charAt(c));
                } catch (IllegalArgumentException e) {
                    throw new BoardFormatException("Row " + (r + 1) + ", column " + (c + 1)
                            + ": " + e.getMessage());
                }
            }
        }
        return new BoardLayout(name, squares);
    }
}