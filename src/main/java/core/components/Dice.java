package core.components;

import java.util.*;

import core.CoreConstants;
import core.interfaces.IToJSON;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utilities.JsonUtilsSimple;

import static core.components.Dice.Type.*;

public class Dice extends Component implements IToJSON {
    public enum Type{
        d3(3),
        d4(4),
        d6(6),
        d8(8),
        d10(10),
        d12(12),
        d20(20),
        dCustom(-1);
        public final int nSides;
        Type(int nSides) {
            this.nSides = nSides;
        }
        static Type sidesToType(int nSides) {
            for (Type t: values()) if (t.nSides == nSides) return t;
            return dCustom;
        }
    }

    public final Type diceType;
    public final int nSides; // Number of sides
    protected int value;  // Current value after last roll
    private double[] pdf;

    public Dice() {
        this(d6);  // By default d6
    }

    public Dice(Type diceType) {
        super(CoreConstants.ComponentType.DICE);
        this.diceType = diceType;
        this.nSides = diceType.nSides;
        this.pdf = new double[nSides];
        Arrays.fill(pdf, 1.0/nSides);
    }
    public Dice(int nSides) {
        super(CoreConstants.ComponentType.DICE);
        this.nSides = nSides;
        this.diceType = sidesToType(nSides);
        this.pdf = new double[nSides];
        Arrays.fill(pdf, 1.0/nSides);
    }
    public Dice(double[] pdf) {
        super(CoreConstants.ComponentType.DICE);
        this.pdf = pdf.clone();
        this.nSides = pdf.length;
        this.diceType = sidesToType(nSides);
    }
    public Dice(JSONObject data) {
        this(((Number) data.get("nSides")).intValue());
        Object pdfObj = data.get("pdf");
        if (pdfObj != null) {
            JSONArray arr = (JSONArray) pdfObj;
            pdf = new double[arr.size()];
            for (int i = 0; i < arr.size(); i++) {
                pdf[i] = ((Number) arr.get(i)).doubleValue();
            }
            double total = Arrays.stream(pdf).sum();
            // The standard JSON format stores numbers to 3 sig fig.
            // We may therefore need to adjust to make sure the PDF sums to 1
            if (Math.abs(total - 1.0) > 0.01)
                throw new IllegalArgumentException("Invalid PDF in Dice: " + Arrays.toString(pdf));
            else if (Math.abs(total - 1.0) > 1e-6) {
                for (int i = 0; i < pdf.length; i++) {
                    pdf[i] /= total;
                }
            }
        }
        if (data.containsKey("value")) {
            this.value = ((Number) data.get("value")).intValue();
        }
        if (data.containsKey("id")) {
            int id = ((Number) data.get("id")).intValue();
            try {
                java.lang.reflect.Field f = Component.class.getDeclaredField("componentID");
                f.setAccessible(true);
                f.set(this, id);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public Dice(String json) {
        this(JsonUtilsSimple.loadJSONFile(json));
    }

    private Dice(Type diceType, int nSides, int value, int ID) {
        super(CoreConstants.ComponentType.DICE, ID);
        this.diceType = diceType;
        this.nSides = nSides;
        this.value = value;
        pdf = new double[0];
    }

    public double[] getPdf() {
        return pdf.clone();
    }

    /**
     * @return current value shown by this die
     */
    public int getValue() {
        return value;
    }

    public void setValue(int v) {
        if (v > nSides || v < 1)
            throw new IllegalArgumentException("Invalid number for die : " + v);
        value = v;
    }

    /**
     * @return number of sides for this die.
     */
    public int getNumberOfSides() {
        return this.nSides;
    }

    /**
     * Rolls the die and returns result for roll in range [1, nSides].
     *
     * @param r - random generator.
     */
    public void roll(Random r) {
        if (pdf == null) {
            value = r.nextInt(this.nSides) + 1;
        } else {
            double p = r.nextDouble();
            double cumulative = 0.0;
            for (int i = 0; i < pdf.length; i++) {
                cumulative += pdf[i];
                if (p <= cumulative) {
                    value = i + 1;
                    return;
                }
            }
            // Should never get here
            throw new AssertionError("Error when rolling custom die, no value selected");
        }
    }

    @Override
    public Dice copy() {
        Dice copy = new Dice(diceType, nSides, value, componentID);
        copy.pdf = Arrays.copyOf(pdf, pdf.length);
        copyComponentTo(copy);
        return copy;
    }

    @Override
    public final int hashCode() {
        return componentID;
    }

    @Override
    public JSONObject toJSON() {
        JSONObject dJSON = new JSONObject();
        dJSON.put("value", value);
        dJSON.put("nSides", nSides);
        if (pdf != null && pdf.length > 0) {
            JSONArray pdfArray = new JSONArray();
            for (double p : pdf) pdfArray.add(p);
            dJSON.put("pdf", pdfArray);
        }
        dJSON.put("id", componentID);
        return dJSON;
    }

}
