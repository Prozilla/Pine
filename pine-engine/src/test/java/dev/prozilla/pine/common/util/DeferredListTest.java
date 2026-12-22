package dev.prozilla.pine.common.util;

import dev.prozilla.pine.common.util.collection.DeferredList;
import dev.prozilla.pine.test.TestLoggingExtension;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestLoggingExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class DeferredListTest {
	
	@Test
	void testModificationDuringIteration() {
		DeferredList<String> deferredList = mockDeferredList();
		
		boolean found = false;
		for (String string : deferredList) {
			if (string.equals("two") && !found) {
				deferredList.remove(string);
				found = true;
			}
		}
	}
	
	@Test
	void testIsIterating() {
		DeferredList<String> deferredList = mockDeferredList();
		assertFalse(deferredList.isIterating());
		
		int iterationCount = 0;
		for (String string : deferredList) {
			assertTrue(deferredList.contains(string));
			
			iterationCount++;
			deferredList.remove(string);
			
			assertTrue(deferredList.isIterating());
			assertFalse(deferredList.getSnapshot().contains(string));
			assertEquals(deferredList.size() - iterationCount, deferredList.snapshotSize());
		}
		
		assertFalse(deferredList.isIterating());
		assertTrue(deferredList.isEmpty());
	}
	
	@Test
	void testSortDuringIteration() {
		DeferredList<String> deferredList = new DeferredList<>();
		deferredList.add("c");
		deferredList.add("a");
		deferredList.add("b");
		
		List<String> visited = new ArrayList<>();
		deferredList.startIteration();
		for (int i = 0; i < deferredList.size(); i++) {
			String item = deferredList.get(i);
			visited.add(item);
			if (i == 0) {
				deferredList.add("d");
				deferredList.sort(Comparator.naturalOrder());
			}
		}
		deferredList.endIteration();
		
		// Iteration sees the original order without mid-loop shuffling
		assertEquals(List.of("c", "a", "b"), visited);
		// Deferred add and deferred sort both apply once iteration ends
		assertEquals(List.of("a", "b", "c", "d"), deferredList);
	}
	
	DeferredList<String> mockDeferredList() {
		DeferredList<String> deferredList = new DeferredList<>();
		deferredList.add("one");
		deferredList.add("two");
		deferredList.add("three");
		return deferredList;
	}
	
}
