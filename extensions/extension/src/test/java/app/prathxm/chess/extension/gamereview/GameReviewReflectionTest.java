/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.extension.gamereview;

import org.junit.Test;

import java.lang.reflect.Constructor;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

/**
 * Contract tests for AppTypes and LocalAnalysisFlow reflection helpers against
 * Chess.com 4.10.29+ R8-stripped kotlinx.serialization and constructor shapes.
 */
public class GameReviewReflectionTest {

    public static final class DummyPlayedMove {
        public final String depth;
        public final float score;

        // Simulates R8-stripped kotlinx.serialization (int seen1, ...) constructor.
        public DummyPlayedMove(int seen1, String depth, float score, Integer mateIn, String moveLan) {
            throw new AssertionError("Serialization constructor must not be selected");
        }

        public DummyPlayedMove(String depth, float score, Integer mateIn, String moveLan) {
            this.depth = depth;
            this.score = score;
        }
    }

    public static final class DummyEvalIntFirst {
        public final int cutoff;
        public final List<String> pv;

        // R8-stripped serialization ctor
        public DummyEvalIntFirst(int seen1, int cutoff, List<String> pv) {
            throw new AssertionError("Serialization constructor must not be selected");
        }

        public DummyEvalIntFirst(int cutoff, List<String> pv) {
            this.cutoff = cutoff;
            this.pv = pv;
        }
    }

    public static final class DummyEvalListFirst {
        public final List<String> pv;
        public final int cutoff;

        public DummyEvalListFirst(List<String> pv, int cutoff) {
            this.pv = pv;
            this.cutoff = cutoff;
        }
    }

    public static final class DummyMovesTally12 {
        public final int totalCount;

        // R8-stripped serialization ctor (13 ints)
        public DummyMovesTally12(int seen1, int a, int b, int c, int d, int e, int f, int g, int h, int i, int j, int k, int l) {
            throw new AssertionError("Serialization constructor must not be selected");
        }

        public DummyMovesTally12(int a, int b, int c, int d, int e, int f, int g, int h, int i, int j, int k, int l) {
            this.totalCount = a + b + c + d + e + f + g + h + i + j + k + l;
        }
    }

    @Test
    public void primaryCtorSkipsSerializationConstructor() throws Exception {
        Constructor<?> ctor = AppTypes.primaryCtor(DummyPlayedMove.class);
        assertNotNull(ctor);
        assertEquals(4, ctor.getParameterTypes().length);
        DummyPlayedMove instance = (DummyPlayedMove) ctor.newInstance("18", 0.5f, null, "e2e4");
        assertEquals("18", instance.depth);
        assertEquals(0.5f, instance.score, 0.0001f);
    }

    @Test
    public void newEvalSupportsBoth41029IntFirstAndLegacyListFirst() throws Exception {
        List<String> pv = Arrays.asList("e2e4", "e7e5", "g1f3");

        Constructor<?> intFirstCtor = AppTypes.primaryCtor(DummyEvalIntFirst.class);
        assertNotNull(intFirstCtor);
        DummyEvalIntFirst eval1 = (DummyEvalIntFirst) LocalAnalysisFlow.newEval(intFirstCtor, true, pv);
        assertEquals(2, eval1.cutoff);
        assertEquals(pv, eval1.pv);

        Constructor<?> listFirstCtor = DummyEvalListFirst.class.getConstructor(List.class, int.class);
        DummyEvalListFirst eval2 = (DummyEvalListFirst) LocalAnalysisFlow.newEval(listFirstCtor, false, pv);
        assertEquals(2, eval2.cutoff);
        assertEquals(pv, eval2.pv);
    }

    @Test
    public void newMovesTallySupports12IntConstructorOn41029() throws Exception {
        Constructor<?> mtCtor = AppTypes.primaryCtor(DummyMovesTally12.class);
        assertNotNull(mtCtor);
        assertEquals(12, mtCtor.getParameterTypes().length);
        int[] counts = {1, 0, 0, 2, 3, 1, 0, 1, 0, 0, 0};
        DummyMovesTally12 tally = (DummyMovesTally12) LocalAnalysisFlow.newMovesTally(mtCtor, counts);
        assertEquals(8, tally.totalCount);
    }
}
