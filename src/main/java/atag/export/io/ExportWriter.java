package atag.export.io;

import org.neo4j.configuration.Config;
import org.neo4j.configuration.GraphDatabaseSettings;
import org.neo4j.kernel.internal.GraphDatabaseAPI;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

/**
 * Writes a document into the Neo4j import directory. Format-agnostic: the caller
 * serializes into the given writer, so it works for any textual export format.
 */
public class ExportWriter {

    @FunctionalInterface
    public interface Content {
        void writeTo(Writer out) throws IOException;
    }

    private final Path importFolder;

    public ExportWriter(GraphDatabaseAPI graphDatabaseAPI) {
        Config config = graphDatabaseAPI.getDependencyResolver().resolveDependency(Config.class);
        this.importFolder = config.get(GraphDatabaseSettings.load_csv_file_url_root);
    }

    /**
     * The content goes to a temporary file that replaces the target only once it is
     * complete, so a failing export leaves neither a truncated file nor a damaged older one.
     */
    public String write(String fileName, Content content) {
        if (fileName.contains(File.separator)) {
            throw new IllegalArgumentException("File name must not contain path separators");
        }
        Path outputPath = importFolder.resolve(fileName);
        Path partPath = importFolder.resolve(fileName + "." + UUID.randomUUID() + ".part");
        try {
            try {
                try (Writer out = Files.newBufferedWriter(partPath)) {
                    content.writeTo(out);
                }
                Files.move(partPath, outputPath, REPLACE_EXISTING, ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(partPath);
            }
            return String.format("%d bytes written to %s", Files.size(outputPath), fileName);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
