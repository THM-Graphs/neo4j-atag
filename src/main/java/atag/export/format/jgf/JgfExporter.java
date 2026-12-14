package atag.export.format.jgf;

import atag.export.Subgraph;
import atag.export.format.Exporter;
import atag.profile.ExportProfile;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.util.TokenBuffer;
import org.neo4j.graphdb.Node;
import org.neo4j.graphdb.Relationship;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.util.Map;

/**
 * Schema-agnostic export into <a href="https://github.com/jsongraph/json-graph-specification">JSON Graph Format</a>.
 * Serializes whatever nodes and edges it is given, without interpreting labels:
 * a graph-oriented exchange format keeps the graph as it is, so the profile only selects
 * the scope and has no vocabulary to contribute here.
 */
public class JgfExporter implements Exporter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> toValue(Subgraph subgraph, ExportProfile profile) {
        try (TokenBuffer buffer = new TokenBuffer(MAPPER, false)) {
            JgfWriter.write(buffer, subgraph.nodes(), subgraph.relationships());
            return MAPPER.readValue(buffer.asParser(), Map.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String render(Subgraph subgraph, ExportProfile profile) {
        StringWriter out = new StringWriter();
        try {
            write(subgraph, profile, out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toString();
    }

    @Override
    public void write(Subgraph subgraph, ExportProfile profile, Writer out) throws IOException {
        try (JsonGenerator generator = MAPPER.createGenerator(out).useDefaultPrettyPrinter()) {
            JgfWriter.write(generator, subgraph.nodes(), subgraph.relationships());
        }
    }

    /**
     * Write an arbitrarily large graph as compact JGF, holding one entity at a time.
     */
    public void stream(Iterable<Node> nodes, Iterable<Relationship> relationships, Writer out) throws IOException {
        try (JsonGenerator generator = MAPPER.createGenerator(out)) {
            JgfWriter.write(generator, nodes, relationships);
        }
    }
}
