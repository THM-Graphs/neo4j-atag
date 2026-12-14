package atag.export;

import atag.importer.ImportProcedures;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.InputFormat;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.neo4j.configuration.Config;
import org.neo4j.configuration.GraphDatabaseSettings;
import org.neo4j.graphdb.GraphDatabaseService;
import org.neo4j.graphdb.QueryExecutionException;
import org.neo4j.harness.junit.extension.Neo4jExtension;
import org.neo4j.internal.helpers.collection.Iterators;
import org.neo4j.kernel.internal.GraphDatabaseAPI;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class JgfFullExportTest {

    @RegisterExtension
    static Neo4jExtension neo4j = Neo4jExtension.builder()
            .withProcedure(ExporterProcedures.class)
            .withProcedure(ImportProcedures.class)
            .withConfig(GraphDatabaseSettings.procedure_unrestricted, List.of("atag.*"))
            .withDisabledServer()
            .build();

    private static final String EXPORT = "CALL atag.export.jgf.all({fileName: $file}) YIELD value RETURN value";

    @BeforeEach
    void setup(GraphDatabaseService db) {
        db.executeTransactionally("MATCH (n) DETACH DELETE n");
    }

    @Test
    void exportsEveryNodeAndRelationship(GraphDatabaseService db) throws IOException {
        db.executeTransactionally("""
                CREATE (a:Person:Entity {name: 'Alice 𝔄', born: date('2012-06-01'), scores: [1, 2]})
                CREATE (b:Person {name: 'Bob'})
                CREATE (:Lonely)
                CREATE (a)-[:KNOWS {since: 2020}]->(b)
                CREATE (b)-[:KNOWS]->(a)
                """);

        String message = export(db, "full.json");
        Path file = importFolder(db).resolve("full.json");
        assertEquals(Files.size(file) + " bytes written to full.json", message);

        String json = Files.readString(file);
        assertTrue(SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_7)
                .getSchema(getClass().getResourceAsStream("/json-graph-schema.json"), InputFormat.JSON)
                .validate(json, InputFormat.JSON).isEmpty());
        JsonNode graph = new ObjectMapper().readTree(json).get("graph");
        assertEquals(3, graph.get("nodes").size());
        assertEquals(2, graph.get("edges").size());

        db.executeTransactionally("MATCH (n) DETACH DELETE n");
        db.executeTransactionally("CALL atag.import.jgfFile('full.json') YIELD nodeCount RETURN nodeCount",
                Map.of(), Iterators::asList);
        assertEquals(1L, (Long) db.executeTransactionally("""
                        MATCH (a:Person:Entity {name: 'Alice 𝔄', born: date('2012-06-01'), scores: [1, 2]})
                              -[:KNOWS {since: 2020}]->(b:Person {name: 'Bob'})-[:KNOWS]->(a), (:Lonely)
                        RETURN count(*) AS count
                        """,
                Map.of(), r -> (Long) Iterators.single(r).get("count")));
    }

    @Test
    void exportsAnEmptyDatabase(GraphDatabaseService db) throws IOException {
        export(db, "empty.json");

        JsonNode graph = new ObjectMapper().readTree(importFolder(db).resolve("empty.json").toFile()).get("graph");
        assertEquals(0, graph.get("nodes").size());
        assertEquals(0, graph.get("edges").size());
    }

    @Test
    void requiresAFileName(GraphDatabaseService db) {
        QueryExecutionException error = assertThrows(QueryExecutionException.class, () -> db.executeTransactionally(
                "CALL atag.export.jgf.all({}) YIELD value RETURN value", Map.of(), Iterators::asList));
        assertTrue(error.getMessage().contains("fileName"));
    }

    @Test
    void failingExportKeepsTheOlderFile(GraphDatabaseService db) throws IOException {
        Path folder = importFolder(db);
        Files.writeString(folder.resolve("kept.json"), "older");
        db.executeTransactionally("CREATE (:Event {at: datetime()})");

        QueryExecutionException error = assertThrows(QueryExecutionException.class, () -> export(db, "kept.json"));

        assertTrue(error.getMessage().contains("property 'at' of node"), error.getMessage());
        assertEquals("older", Files.readString(folder.resolve("kept.json")));
        try (Stream<Path> files = Files.list(folder)) {
            assertTrue(files.noneMatch(f -> f.toString().endsWith(".part")));
        }
    }

    private static String export(GraphDatabaseService db, String fileName) {
        return db.executeTransactionally(EXPORT, Map.of("file", fileName),
                r -> (String) Iterators.single(r).get("value"));
    }

    private static Path importFolder(GraphDatabaseService db) {
        return ((GraphDatabaseAPI) db).getDependencyResolver().resolveDependency(Config.class)
                .get(GraphDatabaseSettings.load_csv_file_url_root);
    }
}
