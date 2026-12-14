package common.util.anim;

import common.io.assets.Admin.StaticPermitted;
import common.system.VImg;
import common.system.fake.FakeImage;

import java.util.Arrays;
import java.util.List;

public abstract class AnimU<T extends AnimU.ImageKeeper> extends AnimD<AnimU<?>, AnimU.UType> {

	public interface EditableType {
		boolean rotate();
	}

	public interface ImageKeeper {
		enum AnimationType {
			SOUL,
			ENEMY,
			UNIT
		}

		VImg getEdi();

		ImgCut getIC();

		MaAnim[] getMA();

		MaModel getMM();

		FakeImage getNum();

		VImg getUni();

		void unload();

		boolean validate(AnimationType type);

		List<String> collectInvalidAnimation(AnimationType type);
	}

	public enum UType implements AnimI.AnimType<AnimU<?>, UType>, EditableType {
		WALK(false), IDLE(false), ATK(true), HB(false), ENTER(true), BURROW_DOWN(true), BURROW_MOVE(false),
		BURROW_UP(true), SOUL(true),
		// additional attack animations, saved as maanim_attack-2, maanim_attack-3 and so on
		ATK_2(true), ATK_3(true), ATK_4(true), ATK_5(true), ATK_6(true), ATK_7(true), ATK_8(true), ATK_9(true),
		ATK_10(true);

		private final boolean rotate;

		private UType(boolean rotate) {
			this.rotate = rotate;
		}

		@Override
		public boolean rotate() {
			return rotate;
		}
	}

	@StaticPermitted
	public static final UType[] TYPE4 = { UType.WALK, UType.IDLE, UType.ATK, UType.HB };
	@StaticPermitted
	public static final UType[] TYPE5 = { UType.WALK, UType.IDLE, UType.ATK, UType.HB, UType.ENTER };
	@StaticPermitted
	public static final UType[] TYPE7 = { UType.WALK, UType.IDLE, UType.ATK, UType.HB, UType.BURROW_DOWN,
			UType.BURROW_MOVE, UType.BURROW_UP };
	@StaticPermitted
	public static final UType[] SOUL = { UType.SOUL };

	/**
	 * maximum amount of additional attack animations an entity animation can have
	 * surely, noone needs more then 10?
	 */
	public static final int MAX_EXTRA_ATK = 9;

	@StaticPermitted
	public static final UType[] EXTRA_ATK = { UType.ATK_2, UType.ATK_3, UType.ATK_4, UType.ATK_5, UType.ATK_6,
			UType.ATK_7, UType.ATK_8, UType.ATK_9, UType.ATK_10 };

	/**
	 * @param extraAtk mmount of additional attack animations
	 * @return mnimation types, the additional attack animations are placed after all default animation types
	 */
	public static UType[] getEntityTypes(int extraAtk) {
		extraAtk = Math.max(0, Math.min(extraAtk, MAX_EXTRA_ATK));

		UType[] ans = Arrays.copyOf(TYPE7, TYPE7.length + extraAtk);

		System.arraycopy(EXTRA_ATK, 0, ans, TYPE7.length, extraAtk);

		return ans;
	}

	protected boolean partial = false;
	public final T loader;

	protected AnimU(String path, T load) {
		super(path);
		loader = load;
	}

	protected AnimU(T load) {
		super("");
		loader = load;
	}

	public int getAtkLen() {
		partial();
		return anims[2].len + 1;
	}

	/**
	 * Get the amount of attack animations, which is the default attack animation and all additional attack animations
	 * @return Amount of attack animations
	 */
	public int getAtkAnimCount() {
		partial();
		return Math.max(1, anims.length - TYPE7.length + 1);
	}

	/**
	 * @param set number of the attack animation, 0 is the default attack animation, 1 is the first additional attack animation and so on
	 * @return length of the attack animation, the default attack animation if the given animation doesn't exist
	 */
	public int getAtkLen(int set) {
		partial();

		if (set <= 0 || set >= getAtkAnimCount())
			return getAtkLen();

		return anims[TYPE7.length + set - 1].len + 1;
	}

	/**
	 * @param set number of the attack animation, 0 is the default attack animation, 1 is the first additional attack animation and so on
	 * @return animation type of the attack animation
	 */
	public static UType getAtkType(int set) {
		return set <= 0 || set > EXTRA_ATK.length ? UType.ATK : EXTRA_ATK[set - 1];
	}

	//check if the animation type is an attack animation
	public static boolean isAtkType(UType type) {
		return type == UType.ATK || (type != null && type.ordinal() >= UType.ATK_2.ordinal());
	}

	@Override
	public EAnimU getEAnim(UType t) {
		check();
		return new EAnimU(this, t);
	}

	public VImg getEdi() {
		return loader.getEdi();
	}

	@Override
	public FakeImage getNum() {
		return loader.getNum();
	}

	public VImg getUni() {
		return loader.getUni();
	}

	@Override
	public void load() {
		loaded = true;
		try {
			imgcut = loader.getIC();
			if (getNum() == null) {
				mamodel = null;
				return;
			}
			parts = imgcut.cut(getNum());
			partial();
		} catch (Exception e) {
			e.printStackTrace();
			loaded = false;
		}
	}

	@Override
	public void unload() {
		loader.unload();
		super.unload();
	}

	public void partial() {
		if (!partial) {
			try {
				partial = true;
				imgcut = loader.getIC();
				mamodel = loader.getMM();
				anims = loader.getMA();
				types = anims.length == 1 ? SOUL : anims.length == 4 ? TYPE4 : anims.length == 5 ? TYPE5 : getEntityTypes(anims.length - TYPE7.length);
			} catch (Exception e) {
				e.printStackTrace();
				partial = false;
			}
		}
	}

}
