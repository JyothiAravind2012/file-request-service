package com.example.filerequest.face;
import java.util.List;
/** Validates a face-api descriptor and formats it as a pgvector literal such as "[0.1,0.2,...]". */
public final class FaceVector {
    public static final int SIZE = 128;
    private FaceVector() {
    }
    public static String toLiteral(List<Double> values) {
        if (values == null || values.size() != SIZE) {
            throw new IllegalArgumentException("Invalid face descriptor");
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < SIZE; i++) {
            Double v = values.get(i);
            if (v == null || !Double.isFinite(v) || !Float.isFinite(v.floatValue())) {
                throw new IllegalArgumentException("Invalid face descriptor");
            }
            if (i > 0) sb.append(',');
            sb.append(v.floatValue());
        }
        return sb.append(']').toString();
    }
}
