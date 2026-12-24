package dev.prozilla.pine.common.system;

import dev.prozilla.pine.test.TestLoggingExtension;
import dev.prozilla.pine.test.TestUtils;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith({TestLoggingExtension.class})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ColorParserTest {
	
	@Test
	void testParser() {
		ColorParser parser = new ColorParser();
		TestUtils.testParser("red", Color.red(), parser);
		TestUtils.testParser("  RebeccaPurple  ", Color.rebeccaPurple(), parser);
		TestUtils.testParser("transparent", Color.transparent(), parser);
		TestUtils.testParser("#f0a", new Color(1f, 0f, 170 / 255f), parser);
		TestUtils.testParser("#f008", new Color(1f, 0f, 0f, 136 / 255f), parser);
		TestUtils.testParser("#FF000080", new Color(1f, 0f, 0f, 128 / 255f), parser);
		TestUtils.testToString(new Color(0.25f, 0.5f, 0.75f, 0.5f), parser);
		TestUtils.testParser("rgb(46, 204, 113)", new Color(46 / 255f, 204 / 255f, 113 / 255f), parser);
		TestUtils.testParser("rgba(255, 0, 0, 50%)", new Color(1f, 0f, 0f, 0.5f), parser);
		TestUtils.testParser("rgb(100%, 50%, 0%)", new Color(1f, 0.5f, 0f), parser);
		TestUtils.testParser("rgb(255 128 0 / 50%)", new Color(1f, 128 / 255f, 0f, 0.5f), parser);
		TestUtils.testParser("hsl(120, 100%, 50%)", Color.lime(), parser);
		TestUtils.testParser("hsl(0.5turn 100% 50% / 25%)", Color.hsla(0.5f, 1f, 0.5f, 0.25f), parser);
		TestUtils.testParser("hsl(-120deg, 100%, 50%)", Color.hsl(-120 / 360f, 1f, 0.5f), parser);
	}
	
	@Test
	void testParserFailure() {
		ColorParser parser = new ColorParser();
		TestUtils.testParserFailure("", parser);
		TestUtils.testParserFailure("notacolor", parser);
		TestUtils.testParserFailure("#12345", ColorParser.INVALID_HEX_ERROR, parser);
		TestUtils.testParserFailure("rgb(255, 0, 0", ColorParser.CLOSING_BRACKET_ERROR, parser);
		TestUtils.testParserFailure("rgb(255, 0, 0 / 0.5)", ColorParser.INVALID_ARGUMENTS_ERROR, parser);
		TestUtils.testParserFailure("rgba(255, 0, 0, abc)", ColorParser.INVALID_NUMBER_ERROR, parser);
	}
	
}
