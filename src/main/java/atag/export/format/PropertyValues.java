package atag.export.format;

import com.fasterxml.jackson.core.JsonGenerator;
import org.neo4j.graphdb.Entity;
import org.neo4j.graphdb.Node;
import org.neo4j.graphdb.spatial.Point;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Map;
import java.util.StringJoiner;
import java.util.stream.Collectors;

/**
 * Shared conversion of Neo4j property values into the primitive types the export
 * formats understand. Keeping this in one place means every format supports the
 * same set of property types.
 */
public final class PropertyValues {

    public static final String POINT_TYPE_KEY = "type";
    public static final String POINT_TYPE = "Point";
    public static final String POINT_SRID_KEY = "srid";
    public static final String POINT_COORDINATES_KEY = "coordinates";

    private PropertyValues() {
    }

    /**
     * Write an entity's properties as a JSON object.
     */
    public static void writeJson(Entity entity, Map<String, Object> properties, JsonGenerator out) throws IOException {
        out.writeStartObject();
        for (Map.Entry<String, Object> property : properties.entrySet()) {
            out.writeFieldName(property.getKey());
            Object value = property.getValue();
            if (value instanceof String str) {
                out.writeString(str);
            } else if (value instanceof Integer i) {
                out.writeNumber(i);
            } else if (value instanceof Long l) {
                out.writeNumber(l);
            } else if (value instanceof Double d) {
                out.writeNumber(d);
            } else if (value instanceof Boolean b) {
                out.writeBoolean(b);
            } else if (value instanceof LocalDate d) {
                out.writeString(d.toString());
            } else if (value instanceof Point point) {
                writePoint(point, out);
            } else if (value instanceof String[] arr) {
                out.writeStartArray();
                for (String s : arr) {
                    out.writeString(s);
                }
                out.writeEndArray();
            } else if (value instanceof long[] arr) {
                out.writeStartArray();
                for (long l : arr) {
                    out.writeNumber(l);
                }
                out.writeEndArray();
            } else if (value instanceof int[] arr) {
                out.writeStartArray();
                for (int i : arr) {
                    out.writeNumber(i);
                }
                out.writeEndArray();
            } else if (value instanceof double[] arr) {
                out.writeStartArray();
                for (double d : arr) {
                    out.writeNumber(d);
                }
                out.writeEndArray();
            } else if (value instanceof boolean[] arr) {
                out.writeStartArray();
                for (boolean b : arr) {
                    out.writeBoolean(b);
                }
                out.writeEndArray();
            } else {
                throw new IllegalArgumentException("Unsupported property type: " + value.getClass().getName()
                        + " (property '" + property.getKey() + "' of "
                        + (entity instanceof Node ? "node " : "relationship ") + entity.getElementId() + ")");
            }
        }
        out.writeEndObject();
    }

    /**
     * A point is written as a GeoJSON-like object so that its coordinate reference system
     * survives: {@code {"type":"Point","srid":4326,"coordinates":[x,y]}}.
     */
    private static void writePoint(Point point, JsonGenerator out) throws IOException {
        out.writeStartObject();
        out.writeStringField(POINT_TYPE_KEY, POINT_TYPE);
        out.writeNumberField(POINT_SRID_KEY, point.getCRS().getCode());
        out.writeArrayFieldStart(POINT_COORDINATES_KEY);
        for (double coordinate : point.getCoordinate().getCoordinate()) {
            out.writeNumber(coordinate);
        }
        out.writeEndArray();
        out.writeEndObject();
    }

    /**
     * Render a single property value as text, for attribute-based formats such as XML.
     */
    public static String asString(Object value) {
        if (value instanceof String[] arr) {
            return String.join(",", arr);
        }
        if (value instanceof long[] arr) {
            return Arrays.stream(arr).mapToObj(String::valueOf).collect(Collectors.joining(","));
        }
        if (value instanceof int[] arr) {
            return Arrays.stream(arr).mapToObj(String::valueOf).collect(Collectors.joining(","));
        }
        if (value instanceof double[] arr) {
            return Arrays.stream(arr).mapToObj(String::valueOf).collect(Collectors.joining(","));
        }
        if (value instanceof boolean[] arr) {
            StringJoiner joiner = new StringJoiner(",");
            for (boolean b : arr) {
                joiner.add(String.valueOf(b));
            }
            return joiner.toString();
        }
        if (value instanceof Point point) {
            return Arrays.stream(point.getCoordinate().getCoordinate())
                    .mapToObj(String::valueOf).collect(Collectors.joining(","));
        }
        return String.valueOf(value);
    }
}
