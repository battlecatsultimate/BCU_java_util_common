package common.battle;

import common.battle.entity.Entity;
import common.util.BattleObj;

//text displayed on top of the battle field, for example the "Can't deploy any more!" message.
public class InfoText extends BattleObj {

	public static final int DEF_TIME = 150;
	public static final int DEF_COLOR = 0xFFFFFF;
	/**
	 * amount of frames each letter takes to appear if typewriter is enabled.
	 * It gets lowered for long texts so the full text is visible before it starts fading out
	 */
	public static final float TYPEWRITER_FRAMES = 2f;
	public final String text;
	//Offset from the base position
	public final float x, y;
	//size multiplier, 1 is the size of the stage name
	public final float size;
	//entity used for text position, null is middle of the screen
	public final Entity parent;
	//frames the text is displayed for
	public final int time, fadeIn, fadeOut;
	//typerwitter style display
	public final boolean typewriter;
	//fill color of the letters as 0xRRGGBB
	public final int color;
	//draw with the font of the system instead of the stage name font, which has few characters
	public final boolean defaultFont;
	private int age = 0;

	public InfoText(String text) {
		this(text, 0, 0, null, 1f, DEF_TIME, 0, 0, false, DEF_COLOR, false);
	}

	public InfoText(String text, float x, float y, Entity parent, float size, int time, int fadeIn, int fadeOut, boolean typewriter, int color, boolean defaultFont) {
		this.text = text == null ? "" : text;
		this.x = x;
		this.y = y;
		this.parent = parent;
		this.size = size;
		this.time = time;
		this.fadeIn = Math.max(0, fadeIn);
		this.fadeOut = Math.max(0, fadeOut);
		this.typewriter = typewriter;
		this.color = color;
		this.defaultFont = defaultFont;
	}

	/**
	 * @param hex color written as RRGGBB, the # in front is optional
	 * @return the color as 0xRRGGBB, or -1 if the text isn't a valid color
	 */
	public static int parseColor(String hex) {
		if (hex == null)
			return -1;

		String str = hex.trim();

		if (str.startsWith("#"))
			str = str.substring(1);

		return str.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(str, 16) : -1;
	}

	public void update() {
		age++;
	}
	public void reset() {
		age = 0;
	}
	public boolean done() {
		return age >= time;
	}
	public float getAlpha() {
		float alpha = 1f;

		if (fadeIn > 0 && age < fadeIn)
			alpha = Math.min(alpha, age / (float) fadeIn);

		int remain = time - age;

		if (fadeOut > 0 && remain < fadeOut)
			alpha = Math.min(alpha, Math.max(0, remain) / (float) fadeOut);

		return alpha;
	}

	/**
	 * @param length length of the text that is actually going to be displayed
	 * @return how many letters of the text are currently visible
	 */
	public int getVisibleChars(int length) {
		if (!typewriter)
			return length;

		float per = Math.min(TYPEWRITER_FRAMES, (time - fadeOut) * 0.5f / Math.max(1, length));

		if (per <= 0)
			return length;

		return Math.min(length, (int) (age / per));
	}

}
