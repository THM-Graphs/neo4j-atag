package atag.export.format.jgf;

import atag.export.format.PropertyValues;
import com.fasterxml.jackson.core.JsonGenerator;
import org.neo4j.graphdb.Entity;
import org.neo4j.graphdb.Label;
import org.neo4j.graphdb.Node;
import org.neo4j.graphdb.Relationship;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.StringJoiner;

/**
 * The single definition of the <a href="https://github.com/jsongraph/json-graph-specification">JSON Graph Format</a>
 * document. Nodes and relationships are consumed one at a time and written straight to the
 * generator, so memory use does not grow with the size of the graph.
 */
final class JgfWriter {

    private JgfWriter() {
    }

    static void write(JsonGenerator out, Iterable<Node> nodes, Iterable<Relationship> relationships) throws IOException {
        out.writeStartObject();
        out.writeObjectFieldStart("graph");
        out.writeStringField("label", OffsetDateTime.now().toString());
        out.writeBooleanField("directed", true);

        out.writeObjectFieldStart("nodes");
        for (Node node : nodes) {
            writeNode(out, node);
        }
        out.writeEndObject();

        out.writeArrayFieldStart("edges");
        for (Relationship relationship : relationships) {
            writeEdge(out, relationship);
        }
        out.writeEndArray();

        out.writeEndObject();
        out.writeEndObject();
    }

    private static void writeNode(JsonGenerator out, Node node) throws IOException {
        StringJoiner labels = new StringJoiner(",");
        for (Label label : node.getLabels()) {
            labels.add(label.name());
        }
        out.writeObjectFieldStart(node.getElementId());
        out.writeStringField("label", labels.toString());
        writeMetadata(out, node);
        out.writeEndObject();
    }

    private static void writeEdge(JsonGenerator out, Relationship relationship) throws IOException {
        out.writeStartObject();
        out.writeStringField("source", relationship.getStartNode().getElementId());
        out.writeStringField("target", relationship.getEndNode().getElementId());
        out.writeStringField("relation", relationship.getType().name());
        writeMetadata(out, relationship);
        out.writeEndObject();
    }

    private static void writeMetadata(JsonGenerator out, Entity entity) throws IOException {
        Map<String, Object> properties = entity.getAllProperties();
        if (!properties.isEmpty()) {
            out.writeFieldName("metadata");
            PropertyValues.writeJson(entity, properties, out);
        }
    }
}
