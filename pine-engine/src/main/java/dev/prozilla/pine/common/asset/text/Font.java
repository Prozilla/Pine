package dev.prozilla.pine.common.asset.text;

import dev.prozilla.pine.common.asset.Asset;
import dev.prozilla.pine.common.asset.RectPacker;
import dev.prozilla.pine.common.asset.image.Texture;
import dev.prozilla.pine.common.asset.pool.AssetPools;
import dev.prozilla.pine.common.math.vector.Vector2f;
import dev.prozilla.pine.common.math.vector.Vector2i;
import dev.prozilla.pine.common.system.Color;
import dev.prozilla.pine.common.system.ResourceUtils;
import dev.prozilla.pine.core.rendering.Renderer;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.stb.STBTruetype.*;
import static org.lwjgl.system.MemoryUtil.memAlloc;
import static org.lwjgl.system.MemoryUtil.memFree;

/**
 * Contains font atlas textures for drawing text.
 *
 * <p>Font textures are created using <a href="https://github.com/nothings/stb/blob/f1c79c02822848a9bed4315b12c8c8f3761e1296/stb_truetype.h">stb_truetype</a></p>
 */
public class Font implements Asset {
	
	private final Map<Integer, Float> kerning = new HashMap<>();
	private final Map<Integer, Atlas> bitmapAtlases = new HashMap<>();
	private final Atlas sdfAtlas;
	
	private float lineHeight;
	private float baselineOffset;
	public String path;
	
	private int holderCount;
	
	public static final String BODY_FONT_PATH = "/fonts/Rubik.ttf";
	public static final String MONO_FONT_PATH = "/fonts/JetBrainsMono.ttf";
	
	public static final int DEFAULT_SIZE = 16;
	public static final String DEFAULT_FONT_PATH = BODY_FONT_PATH;
	
	public static final int FIRST_CHAR = 32;
	public static final int CHAR_COUNT = 224;
	public static final int DEL_CHAR = 127;
	
	/** The pixel height at which SDF glyphs are generated. */
	public static final int SDF_BASE_SIZE = 32;
	/** Maximum pixel size rendered using a bitmap atlas instead of SDF. */
	public static final int BITMAP_MAX_SIZE = 24;
	/** The amount of texels around each glyph that store distance information. */
	public static final int GLYPH_PADDING = Texture.SIGNED_DISTANCE_FIELD_PADDING;
	public static final int ATLAS_SIZE = 1024;
	private static final int ATLAS_MARGIN = 1;
	private static final int BITMAP_ATLAS_MARGIN = 2;
	private static final int SUBPIXEL_SCALE = 3;
	private static final int LCD_FILTER_RADIUS = 2;
	private static final int[] LCD_FILTER_WEIGHTS = { 8, 77, 86, 77, 8 };
	
	/**
	 * Creates a font from a TTF input stream.
	 */
	public Font(InputStream inputStream, String path) throws IOException {
		this(inputStream);
		this.path = path;
	}
	
	/**
	 * Creates a font from a TTF input stream.
	 */
	public Font(InputStream inputStream) throws IOException {
		byte[] fontBytes = inputStream.readAllBytes();
		sdfAtlas = createAtlasWithFontInfo(fontBytes, this::createSDFAtlas);
	}
	
	private Atlas createSDFAtlas(STBTTFontinfo fontInfo) throws IOException {
		float scale = stbtt_ScaleForPixelHeight(fontInfo, SDF_BASE_SIZE);
		loadMetrics(fontInfo, scale);
		loadKerning(fontInfo, scale);
		return packSDFAtlas(fontInfo, scale);
	}
	
	private void loadMetrics(STBTTFontinfo fontInfo, float scale) {
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer ascentBuffer = stack.mallocInt(1);
			IntBuffer descentBuffer = stack.mallocInt(1);
			IntBuffer lineGapBuffer = stack.mallocInt(1);
			
			stbtt_GetFontVMetrics(fontInfo, ascentBuffer, descentBuffer, lineGapBuffer);
			
			int ascent = ascentBuffer.get(0);
			int descent = descentBuffer.get(0);
			int lineGap = lineGapBuffer.get(0);
			lineHeight = (ascent - descent + lineGap) * scale;
			baselineOffset = (descent - lineGap * 0.5f) * scale;
		}
	}
	
	private void loadKerning(STBTTFontinfo fontInfo, float scale) {
		int[] glyphIndices = new int[CHAR_COUNT];
		for (int i = 0; i < CHAR_COUNT; i++) {
			int codepoint = FIRST_CHAR + i;
			if (codepoint != DEL_CHAR) {
				glyphIndices[i] = stbtt_FindGlyphIndex(fontInfo, codepoint);
			}
		}
		
		for (int i = 0; i < CHAR_COUNT; i++) {
			if (glyphIndices[i] == 0) {
				continue;
			}
			int firstCodepoint = FIRST_CHAR + i;
			for (int j = 0; j < CHAR_COUNT; j++) {
				if (glyphIndices[j] == 0) {
					continue;
				}
				int kernAdvance = stbtt_GetGlyphKernAdvance(fontInfo, glyphIndices[i], glyphIndices[j]);
				if (kernAdvance != 0) {
					kerning.put(createKerningKey(firstCodepoint, FIRST_CHAR + j), kernAdvance * scale);
				}
			}
		}
	}
	
	private Atlas packSDFAtlas(STBTTFontinfo fontInfo, float scale) throws IOException {
		ByteBuffer alphaMask = BufferUtils.createByteBuffer(ATLAS_SIZE * ATLAS_SIZE);
		RectPacker packer = new RectPacker(ATLAS_SIZE, ATLAS_SIZE, ATLAS_MARGIN);
		Map<Character, Glyph> glyphs = new HashMap<>(CHAR_COUNT);
		
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer widthBuffer = stack.mallocInt(1);
			IntBuffer heightBuffer = stack.mallocInt(1);
			IntBuffer offsetXBuffer = stack.mallocInt(1);
			IntBuffer offsetYBuffer = stack.mallocInt(1);
			IntBuffer advanceBuffer = stack.mallocInt(1);
			IntBuffer leftSideBearingBuffer = stack.mallocInt(1);
			
			for (int codepoint = FIRST_CHAR; codepoint < FIRST_CHAR + CHAR_COUNT; codepoint++) {
				if (codepoint == DEL_CHAR) {
					continue;
				}
				char character = (char)codepoint;
				
				stbtt_GetCodepointHMetrics(fontInfo, codepoint, advanceBuffer, leftSideBearingBuffer);
				float advance = advanceBuffer.get(0) * scale;
				
				ByteBuffer distanceField = stbtt_GetCodepointSDF(fontInfo, scale, codepoint, GLYPH_PADDING,
					(byte)Texture.SIGNED_DISTANCE_FIELD_EDGE, Texture.SIGNED_DISTANCE_FIELD_SCALE,
					widthBuffer, heightBuffer, offsetXBuffer, offsetYBuffer);
				
				// Whitespace characters
				if (distanceField == null) {
					glyphs.put(character, Glyph.whitespace(advance));
					continue;
				}
				
				try {
					int glyphWidth = widthBuffer.get(0);
					int glyphHeight = heightBuffer.get(0);
					Vector2i position = packer.pack(glyphWidth, glyphHeight);
					if (position == null) {
						throw new IOException("Font atlas is too small");
					}
					
					writeGlyph(distanceField, glyphWidth, glyphHeight, alphaMask, ATLAS_SIZE, position);
					
					float regionY = ATLAS_SIZE - (position.y + glyphHeight);
					float offsetX = offsetXBuffer.get(0);
					float offsetY = offsetYBuffer.get(0) + glyphHeight;
					glyphs.put(character, new Glyph(position.x, regionY, glyphWidth, glyphHeight, offsetX, offsetY, advance));
				} finally {
					stbtt_FreeSDF(distanceField);
				}
			}
		}
		
		Texture texture = createAtlasTexture(ATLAS_SIZE, ATLAS_SIZE, alphaMask, Texture.Encoding.SIGNED_DISTANCE_FIELD);
		return new Atlas(texture, glyphs);
	}
	
	/**
	 * Draws text on the screen at the given coordinates using this font.
	 * @param renderer The renderer to use
	 * @param text The text to draw
	 * @param x The x position
	 * @param y The y position
	 * @param z The z position
	 * @param color The color to draw the text in
	 * @param fontSize The font size, in pixels
	 */
	public void drawText(Renderer renderer, CharSequence text, float x, float y, float z, Color color, float fontSize) {
		if (fontSize <= 0) {
			return;
		}
		
		float scale = getScale(fontSize);
		float scaledLineHeight = lineHeight * scale;
		float textHeight = getHeight(text, fontSize);
		
		float lineX = renderer.snapLocalX(x);
		float drawX = lineX;
		float drawY = renderer.snapLocalY(y + (textHeight - scaledLineHeight) - baselineOffset * scale);
		
		Atlas atlas = getAtlas(fontSize);
		float glyphScale = atlas == sdfAtlas ? scale : 1f;
		
		char previous = 0;
		for (int i = 0; i < text.length(); i++) {
			char character = text.charAt(i);
			if (character == '\n') {
				drawY = renderer.snapLocalY(drawY - scaledLineHeight);
				drawX = lineX;
				previous = 0;
				continue;
			}
			if (character == '\r') {
				continue;
			}
			
			Glyph glyph = atlas.glyphs.get(character);
			if (glyph == null) {
				continue;
			}
			
			if (previous != 0) {
				drawX += getKerning(previous, character) * scale;
			}
			
			if (glyph.width > 0 && glyph.height > 0) {
				renderer.drawQuad(atlas.texture,
					drawX + glyph.offsetX * glyphScale, drawY - glyph.offsetY * glyphScale, z,
					glyph.regionX, glyph.regionY, glyph.regionWidth, glyph.regionHeight,
					glyph.width * glyphScale, glyph.height * glyphScale, color);
			}
			
			drawX += glyph.advance * glyphScale;
			previous = character;
		}
	}
	
	public Vector2f getSize(CharSequence text) {
		return getSize(text, Font.DEFAULT_SIZE);
	}
	
	public Vector2f getSize(CharSequence text, float fontSize) {
		return new Vector2f(getWidth(text, fontSize), getHeight(text, fontSize));
	}
	
	public float getWidth(CharSequence text) {
		return getWidth(text, Font.DEFAULT_SIZE);
	}
	
	/**
	 * Calculates the width of a character sequence in this font.
	 * @param text The character sequence
	 * @param fontSize The font size, in pixels
	 * @return The width of the character sequence.
	 */
	public float getWidth(CharSequence text, float fontSize) {
		float maxWidth = 0;
		float lineWidth = 0;
		char previous = 0;
		for (int i = 0; i < text.length(); i++) {
			char character = text.charAt(i);
			if (character == '\n') {
				maxWidth = Math.max(maxWidth, lineWidth);
				lineWidth = 0;
				previous = 0;
				continue;
			}
			if (character == '\r') {
				continue;
			}
			Glyph glyph = sdfAtlas.glyphs.get(character);
			if (glyph != null) {
				if (previous != 0) {
					lineWidth += getKerning(previous, character);
				}
				lineWidth += glyph.advance;
				previous = character;
			}
		}
		return Math.max(maxWidth, lineWidth) * getScale(fontSize);
	}
	
	/**
	 * Returns the amount of kerning between two characters.
	 * @param first The first character
	 * @param second The second character
	 * @return The amount of kerning.
	 */
	private float getKerning(char first, char second) {
		return !kerning.isEmpty() ? kerning.getOrDefault(createKerningKey(first, second), 0f) : 0f;
	}
	
	public float getHeight(CharSequence text) {
		return getHeight(text, Font.DEFAULT_SIZE);
	}
	
	/**
	 * Calculates the height of a character sequence in this font.
	 * @param text The character sequence
	 * @param fontSize The font size, in pixels
	 * @return The height of the character sequence.
	 */
	public float getHeight(CharSequence text, float fontSize) {
		int lineCount = 1;
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) == '\n') {
				lineCount++;
			}
		}
		return lineCount * lineHeight * getScale(fontSize);
	}
	
	/**
	 * Calculates the scale factor for drawing this font at a given size.
	 * @param fontSize The font size, in pixels
	 */
	public float getScale(float fontSize) {
		return fontSize / SDF_BASE_SIZE;
	}
	
	/**
	 * Returns the ideal atlas for a given font size.
	 */
	private Atlas getAtlas(float fontSize) {
		int roundedSize = Math.round(fontSize);
		if (roundedSize >= 1 && roundedSize <= BITMAP_MAX_SIZE && Math.abs(fontSize - roundedSize) < 0.01f) {
			Atlas bitmapAtlas = getBitmapAtlas(roundedSize);
			if (bitmapAtlas != null) {
				return bitmapAtlas;
			}
		}
		return sdfAtlas;
	}
	
	/**
	 * Returns the bitmap atlas for a given font size, in pixels.
	 */
	private Atlas getBitmapAtlas(int pixelSize) {
		if (bitmapAtlases.containsKey(pixelSize) || path == null) {
			return bitmapAtlases.get(pixelSize);
		}
		
		Atlas atlas = null;
		try (InputStream inputStream = ResourceUtils.getResourceStream(path)) {
			atlas = createBitmapAtlas(inputStream.readAllBytes(), pixelSize);
		} catch (IOException | RuntimeException ignored) {
			// Fall back to SDF atlas when bitmap rasterization is unavailable
		}
		bitmapAtlases.put(pixelSize, atlas);
		return atlas;
	}
	
	private Atlas createBitmapAtlas(byte[] fontBytes, int pixelSize) throws IOException {
		return createAtlasWithFontInfo(fontBytes, (fontInfo) -> {
			int initialHeight = pixelSize <= 16 ? 256 : 512;
			for (int atlasHeight = initialHeight; atlasHeight <= ATLAS_SIZE * 2; atlasHeight *= 2) {
				Atlas atlas = packBitmapAtlas(fontInfo, pixelSize, ATLAS_SIZE, atlasHeight);
				if (atlas != null) {
					return atlas;
				}
			}
			return null;
		});
	}
	
	private Atlas packBitmapAtlas(STBTTFontinfo fontInfo, int pixelSize, int atlasWidth, int atlasHeight) {
		float scale = stbtt_ScaleForPixelHeight(fontInfo, pixelSize);
		float subpixelScale = scale * SUBPIXEL_SCALE;
		
		ByteBuffer alphaMask = BufferUtils.createByteBuffer(atlasWidth * atlasHeight);
		ByteBuffer glyphBitmap = null;
		RectPacker packer = new RectPacker(atlasWidth, atlasHeight, BITMAP_ATLAS_MARGIN);
		Map<Character, Glyph> glyphs = new HashMap<>(CHAR_COUNT);
		
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer leftBuffer = stack.mallocInt(1);
			IntBuffer topBuffer = stack.mallocInt(1);
			IntBuffer rightBuffer = stack.mallocInt(1);
			IntBuffer bottomBuffer = stack.mallocInt(1);
			IntBuffer advanceBuffer = stack.mallocInt(1);
			IntBuffer leftSideBearingBuffer = stack.mallocInt(1);
			
			for (int codepoint = FIRST_CHAR; codepoint < FIRST_CHAR + CHAR_COUNT; codepoint++) {
				if (codepoint == DEL_CHAR) {
					continue;
				}
				
				stbtt_GetCodepointHMetrics(fontInfo, codepoint, advanceBuffer, leftSideBearingBuffer);
				float advance = advanceBuffer.get(0) * scale;
				
				stbtt_GetCodepointBitmapBox(fontInfo, codepoint, subpixelScale, scale, leftBuffer, topBuffer, rightBuffer, bottomBuffer);
				int left = leftBuffer.get(0);
				int right = rightBuffer.get(0);
				int bottom = bottomBuffer.get(0);
				int rawWidth = right - left;
				int rawHeight = bottom - topBuffer.get(0);
				
				if (rawWidth <= 0 || rawHeight <= 0) {
					glyphs.put((char)codepoint, Glyph.whitespace(advance));
					continue;
				}
				
				int filteredWidth = rawWidth + LCD_FILTER_RADIUS * 2;
				Vector2i position = packer.pack(filteredWidth, rawHeight);
				if (position == null) {
					return null;
				}
				
				int requiredSize = rawWidth * rawHeight;
				if (glyphBitmap == null || glyphBitmap.capacity() < requiredSize) {
					glyphBitmap = BufferUtils.createByteBuffer(requiredSize);
				}
				stbtt_MakeCodepointBitmap(fontInfo, glyphBitmap, rawWidth, rawHeight, rawWidth, subpixelScale, scale, codepoint);
				
				writeLcdFilteredGlyph(glyphBitmap, rawWidth, rawHeight, alphaMask, atlasWidth, position);
				
				float regionY = atlasHeight - (position.y + rawHeight);
				float offsetX = (float)(left - LCD_FILTER_RADIUS) / SUBPIXEL_SCALE;
				float quadWidth = (float)filteredWidth / SUBPIXEL_SCALE;
				glyphs.put((char)codepoint, new Glyph(position.x, regionY, filteredWidth, rawHeight, offsetX, bottom, quadWidth, rawHeight, advance));
			}
		}
		
		Texture texture = createAtlasTexture(atlasWidth, atlasHeight, alphaMask, Texture.Encoding.BITMAP_FONT);
		return new Atlas(texture, glyphs);
	}
	
	private Texture createAtlasTexture(int width, int height, ByteBuffer alphaMask, Texture.Encoding encoding) {
		ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				int sourceIndex = y * width + x;
				int destinationIndex = ((height - 1 - y) * width + x) * 4;
				
				pixels.put(destinationIndex, (byte)0xFF);
				pixels.put(destinationIndex + 1, (byte)0xFF);
				pixels.put(destinationIndex + 2, (byte)0xFF);
				pixels.put(destinationIndex + 3, alphaMask.get(sourceIndex));
			}
		}
		pixels.flip();
		return new Texture(path, width, height, pixels, Texture.Wrap.CLAMP_TO_EDGE, Texture.Filter.LINEAR, encoding);
	}
	
	@Override
	public String getPath() {
		return path;
	}
	
	@Override
	public void hold() {
		holderCount++;
	}
	
	@Override
	public void drop() {
		holderCount--;
		checkHoldState();
	}
	
	@Override
	public int getHolderCount() {
		return holderCount;
	}
	
	/**
	 * Deletes this font.
	 */
	@Override
	public void destroy() {
		AssetPools.fonts.remove(this);
		sdfAtlas.texture.destroy();
		for (Atlas atlas : bitmapAtlases.values()) {
			if (atlas != null) {
				atlas.texture.destroy();
			}
		}
		bitmapAtlases.clear();
	}
	
	private static Atlas createAtlasWithFontInfo(byte[] fontBytes, AtlasLoader loader) throws IOException {
		ByteBuffer fontBuffer = memAlloc(fontBytes.length);
		fontBuffer.put(fontBytes).flip();
		STBTTFontinfo fontInfo = STBTTFontinfo.malloc();
		try {
			if (!stbtt_InitFont(fontInfo, fontBuffer)) {
				throw new IOException("Failed to initialize font");
			}
			return loader.load(fontInfo);
		} finally {
			fontInfo.free();
			memFree(fontBuffer);
		}
	}
	
	private static void writeGlyph(ByteBuffer source, int width, int height, ByteBuffer atlas, int atlasWidth, Vector2i position) {
		for (int row = 0; row < height; row++) {
			int sourceRowOffset = row * width;
			int destinationRowOffset = (position.y + row) * atlasWidth + position.x;
			for (int column = 0; column < width; column++) {
				atlas.put(destinationRowOffset + column, source.get(sourceRowOffset + column));
			}
		}
	}
	
	private static void writeLcdFilteredGlyph(ByteBuffer source, int sourceWidth, int height, ByteBuffer atlas, int atlasWidth, Vector2i position) {
		int filteredWidth = sourceWidth + LCD_FILTER_RADIUS * 2;
		for (int row = 0; row < height; row++) {
			int sourceRowOffset = row * sourceWidth;
			int destinationRowOffset = (position.y + row) * atlasWidth + position.x;
			for (int filteredX = 0; filteredX < filteredWidth; filteredX++) {
				int sourceX = filteredX - LCD_FILTER_RADIUS;
				int sum = 0;
				for (int filterOffset = -LCD_FILTER_RADIUS; filterOffset <= LCD_FILTER_RADIUS; filterOffset++) {
					int sampleX = sourceX + filterOffset;
					if (sampleX >= 0 && sampleX < sourceWidth) {
						sum += (source.get(sourceRowOffset + sampleX) & 0xFF) * LCD_FILTER_WEIGHTS[filterOffset + LCD_FILTER_RADIUS];
					}
				}
				atlas.put(destinationRowOffset + filteredX, (byte)((sum + 128) >> 8));
			}
		}
	}
	
	private static int createKerningKey(int first, int second) {
		return (first << 16) | (second & 0xFFFF);
	}
	
	public static Font createDefault() throws RuntimeException {
		try (InputStream inputStream = ResourceUtils.getResourceStream(Font.DEFAULT_FONT_PATH)) {
			return new Font(inputStream, DEFAULT_FONT_PATH);
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}
	
	@FunctionalInterface
	private interface AtlasLoader {
		
		Atlas load(STBTTFontinfo fontInfo) throws IOException;
		
	}
	
	private record Atlas(Texture texture, Map<Character, Glyph> glyphs) {}
	
	private record Glyph(float regionX, float regionY, float regionWidth, float regionHeight, float offsetX,
		float offsetY, float width, float height, float advance) {
		
		private Glyph(float regionX, float regionY, float regionWidth, float regionHeight, float offsetX, float offsetY, float advance) {
			this(regionX, regionY, regionWidth, regionHeight, offsetX, offsetY, regionWidth, regionHeight, advance);
		}
		
		private static Glyph whitespace(float advance) {
			return new Glyph(0, 0, 0, 0, 0, 0, advance);
		}
		
	}
	
}
