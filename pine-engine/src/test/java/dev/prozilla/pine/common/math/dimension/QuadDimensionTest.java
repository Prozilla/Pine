package dev.prozilla.pine.common.math.dimension;

import dev.prozilla.pine.test.TestLoggingExtension;
import dev.prozilla.pine.test.TestUtils;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(TestLoggingExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class QuadDimensionTest {

	@Test
	void testEquals() {
		QuadDimension first = new QuadDimension(20, 30);
		QuadDimension second = new QuadDimension(20, 30);
		
		assertEquals(first, second, "quad dimensions with equal dimensions should be equal");
	}
	
	@Test
	void testParser() {
		TestUtils.testParser("15", new QuadDimension(15), new QuadDimensionParser());
		TestUtils.testParser("20 30", new QuadDimension(30, 20), new QuadDimensionParser());
		TestUtils.testParser("10 20 30", new QuadDimension(20, 10, 20, 30), new QuadDimensionParser());
		TestUtils.testParser("10 20 30 40", new QuadDimension(40, 10, 20, 30), new QuadDimensionParser());
	}
	
	@Test
	void testClone() {
		TestUtils.testCloneable(new QuadDimension(20, 30));
	}
	
	@Test
	void testToString() {
		TestUtils.testToString(new QuadDimension(20, 30), new QuadDimensionParser());
	}
}
