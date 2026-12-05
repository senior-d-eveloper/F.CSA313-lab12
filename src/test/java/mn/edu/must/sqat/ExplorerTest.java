package mn.edu.must.sqat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

/**
 * Хэсэг C: Мини bounded model checker.
 * Гүн 0..5 хүртэлх БҮХ event-ийн дарааллыг эхний бохь {0, 1, 3} дээр гүйцэтгэж
 * I1-I3 инвариантуудыг шалгана. Гүнийг өсгөж (iterative deepening) хайдаг тул
 * эхний олдсон зөрчил нь хамгийн богино сөрөг жишээ болно.
 */
class ExplorerTest {

    static final String[] NAMES = {"insertCoin", "ejectCoin", "turnCrank", "refill(2)"};
    @SuppressWarnings("unchecked")
    static final Consumer<GumballMachine>[] EVENTS = new Consumer[] {
        (Consumer<GumballMachine>) GumballMachine::insertCoin,
        (Consumer<GumballMachine>) GumballMachine::ejectCoin,
        (Consumer<GumballMachine>) GumballMachine::turnCrank,
        (Consumer<GumballMachine>) m -> m.refill(2)
    };
    static final int MAX_DEPTH = 5;
    static final int[] INITIAL = {0, 1, 3};

    /** Зөрчигдсөн инвариантын нэрс (хоосон бол зөрчилгүй). */
    static List<String> violations(GumballMachine m) {
        List<String> v = new ArrayList<>();
        if (!(m.getGumballs() >= 0)) v.add("I1 (gumballs >= 0)");
        if ((m.getState() == GumballMachine.State.SOLD_OUT) != (m.getGumballs() == 0))
            v.add("I2 (SOLD_OUT <=> gumballs == 0)");
        if (m.hasCoin() != (m.getState() == GumballMachine.State.READY))
            v.add("I3 (hasCoin <=> READY)");
        return v;
    }

    @Test
    void allSequencesUpToDepth5SatisfyInvariants() {
        long checked = 0, nonEmpty = 0, violating = 0;
        String shortest = null;

        for (int depth = 0; depth <= MAX_DEPTH; depth++) {
            int total = (int) Math.pow(EVENTS.length, depth);
            long violAtDepth = 0;
            for (int init : INITIAL) {
                for (int code = 0; code < total; code++) {
                    // code-ийг 4-тын тооллын системээр задлаж дараалал гаргана
                    int[] seq = new int[depth];
                    for (int i = depth - 1, c = code; i >= 0; i--, c /= EVENTS.length)
                        seq[i] = c % EVENTS.length;

                    GumballMachine m = new GumballMachine(init);
                    for (int e : seq) EVENTS[e].accept(m);

                    checked++;
                    if (depth > 0) nonEmpty++;
                    List<String> v = violations(m);
                    if (!v.isEmpty()) {
                        violating++;
                        violAtDepth++;
                        if (shortest == null) {
                            shortest = "эхний бохь=" + init + ", дараалал=" + describe(seq)
                                    + ", гүн=" + depth + ", зөрчил=" + v
                                    + ", төлөв=" + m.getState() + ", hasCoin=" + m.hasCoin()
                                    + ", gumballs=" + m.getGumballs();
                        }
                    }
                }
            }
            System.out.printf("гүн %d: %d дараалал x %d эхлэл, зөрчилтэй %d%n",
                    depth, total, INITIAL.length, violAtDepth);
        }

        System.out.println("Шалгасан нийт дараалал (гүн 0..5, 3 эхлэл): " + checked);
        System.out.println("Үүнээс хоосон бус дараалал: " + nonEmpty);
        System.out.println("Зөрчилтэй дараалал: " + violating);
        System.out.println("Хамгийн богино сөрөг жишээ: " + (shortest == null ? "байхгүй" : shortest));

        assertEquals(4095, checked, "бүх дарааллыг шалгаагүй");
        assertEquals(0, violating, "Инвариант зөрчигдлөө. Хамгийн богино сөрөг жишээ: " + shortest);
    }

    static String describe(int[] seq) {
        List<String> s = new ArrayList<>();
        for (int e : seq) s.add(NAMES[e]);
        return s.toString();
    }
}
