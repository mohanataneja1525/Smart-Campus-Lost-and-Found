package filehandling;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.StreamTokenizer;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses key-value campus configuration or matching-rule text files using
 * java.io.StreamTokenizer (Lectures 49-54).
 *
 * Example file format:
 *   # Smart Campus Matching Weights
 *   categoryWeight 30
 *   nameWeight 25
 *   defaultDesk "Main Gate Security Block"
 */
public class TokenConfigParser {

    public Map<String, Object> parseConfigFile(String filePath) throws IOException {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IOException("Config file path cannot be empty.");
        }
        File file = new File(filePath.trim());
        if (!file.exists() || !file.isFile()) {
            throw new FileNotFoundException("Token config file not found: " + file.getPath());
        }

        Map<String, Object> parsed = new LinkedHashMap<>();
        try (BufferedReader reader = new BufferedReader(
                new FileReader(file, StandardCharsets.UTF_8))) {
            StreamTokenizer tokenizer = new StreamTokenizer(reader);
            tokenizer.resetSyntax();
            tokenizer.wordChars('a', 'z');
            tokenizer.wordChars('A', 'Z');
            tokenizer.wordChars('_', '_');
            tokenizer.wordChars('-', '-');
            tokenizer.whitespaceChars(0, ' ');
            tokenizer.parseNumbers();
            tokenizer.quoteChar('"');
            tokenizer.commentChar('#');
            tokenizer.slashSlashComments(true);
            tokenizer.eolIsSignificant(true);

            while (tokenizer.nextToken() != StreamTokenizer.TT_EOF) {
                if (tokenizer.ttype == StreamTokenizer.TT_EOL) {
                    continue;
                }
                if (tokenizer.ttype != StreamTokenizer.TT_WORD) {
                    throw new IOException("Expected key identifier at line " + tokenizer.lineno());
                }
                String key = tokenizer.sval;
                int valToken = tokenizer.nextToken();
                if (valToken == StreamTokenizer.TT_NUMBER) {
                    parsed.put(key, Double.valueOf(tokenizer.nval));
                } else if (valToken == StreamTokenizer.TT_WORD || valToken == '"') {
                    parsed.put(key, tokenizer.sval);
                } else {
                    throw new IOException("Missing or invalid value for key '" + key
                            + "' at line " + tokenizer.lineno());
                }
            }
        }
        return parsed;
    }
}
