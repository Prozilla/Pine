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
		assertFalse(deferredList.isIterating(), "list should detect iterations correctly");
		
		int iterationCount = 0;
		for (String string : deferredList) {
			assertTrue(deferredList.contains(string), "iterator should return elements from the list");
			
			iterationCount++;
			deferredList.remove(string);
			
			assertTrue(deferredList.isIterating(), "list should detect iterations correctly");
			assertFalse(deferredList.getSnapshot().contains(string), "snapshot should reflect deferred additions");
			assertEquals(deferredList.size() - iterationCount, deferredList.snapshotSize(), "snapshot size should reflect deferred additions");
		}
		
		assertFalse(deferredList.isIterating(), "list should detect iterations correctly");
		assertTrue(deferredList.isEmpty(), "removing should be deferred");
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
		
		assertEquals(List.of("c", "a", "b"), visited, "list should not be modified during iteration");
		assertEquals(List.of("a", "b", "c", "d"), deferredList, "sorting and adding should be deferred");
	}
	
	DeferredList<String> mockDeferredList() {
		DeferredList<String> deferredList = new DeferredList<>();
		deferredList.add("one");
		deferredList.add("two");
		deferredList.add("three");
		return deferredList;
	}
	
}
