package common.battle.data;

import common.CommonStatic;
import common.io.json.JsonClass;
import common.io.json.JsonClass.NoTag;
import common.io.json.JsonClass.RType;
import common.io.json.JsonField;
import common.pack.Identifier;
import common.pack.PackData;
import common.pack.UserProfile;
import common.system.BasedCopable;
import common.util.Data;
import common.util.stage.Music;

@JsonClass(read = RType.FILL, noTag = NoTag.LOAD)
public class AtkDataModel extends Data implements MaskAtk, BasedCopable<AtkDataModel, CustomEntity> {

	@JsonField(block = true)
	public final CustomEntity ce;
	public String str = "";
	public int atk, pre = 1, ld0, ld1, targ = TCH_N, count = -1, dire = 1, alt = 0, move = 0;
	public int moveTime, moveEase;
	/**
	 * HIT_ options of this attack, negative while not converted from {@link #dire} yet.
	 * dire is only kept for older versions and for code telling friendly attacks apart
	 * i hope this works
	 */
	public int hit = -1;
	public boolean range = true, specialTrait = false; //Special trait makes attacks that ignore traits consider traits, and attacks that don't do

	//sound which is played when this attack hits something, {@code null} uses the default hit sound
	public Identifier<Music> sound = null;
	//Attack set this attack belongs to, each set uses its own attack animation
	public int set = 0;

	@JsonField
	public Proc proc;

	public AtkDataModel(CustomEntity ent) {
		ce = ent;
		str = ce.getAvailable(str);
		proc = Proc.blank();
	}

	protected AtkDataModel(CustomEntity ene, AtkDataModel adm) {
		ce = ene;
		str = ce.getAvailable(adm.str);
		atk = adm.atk;
		pre = adm.pre;
		ld0 = adm.ld0;
		ld1 = adm.ld1;
		range = adm.range;
		specialTrait = adm.specialTrait;
		dire = adm.dire;
		hit = adm.hit;
		sound = adm.sound == null ? null : adm.sound.clone();
		set = adm.set;
		count = adm.count;
		targ = adm.targ;
		alt = adm.alt;
		move = adm.move;
		moveTime = adm.moveTime;
		moveEase = adm.moveEase;
		proc = adm.proc == null ? Proc.blank() : adm.proc.clone();
	}

	protected AtkDataModel(CustomEntity ene, MaskEntity me, int i) {
		ce = ene;
		str = ce.getAvailable("copied");
		int[][] dat = me.rawAtkData();
		MaskAtk am = me.getAtkModel(i);
		if (dat[i][2] == 1)
			proc = am.getProc().clone();
		else
			proc = Proc.blank();
		ld0 = am.getShortPoint();
		ld1 = am.getLongPoint();
		pre = dat[i][1];
		atk = dat[i][0];
		range = am.isRange();
		dire = am.getDire();
		hit = am.getHit();
		sound = am.getSound();
		set = am.getSet();
		count = am.loopCount();
		targ = am.getTarget();
		alt = am.getAltAbi();
		move = am.getMove();
		moveTime = am.getMoveTime();
		moveEase = am.getMoveEase();
	}

	@Override
	public AtkDataModel clone() {
		return new AtkDataModel(ce, this);
	}

	@Override
	public AtkDataModel copy(CustomEntity nce) {
		return new AtkDataModel(nce, this);
	}

	@Override
	public int getAltAbi() {
		return alt;
	}

	@Override
	public int getAtk() {
		return atk;
	}

	@Override
	public int getDire() {
		return dire;
	}

	@Override
	public int getHit() {
		if (hit < 0)
			hit = convertDire();

		return hit;
	}

	public void setHit(int val) {
		hit = val;

		boolean enemy = (val & HIT_ENEMY) != 0;
		boolean ally = (val & HIT_ALLY) != 0;

		if (enemy)
			dire = ally ? 2 : 1;
		else if (ally)
			dire = -1;
		else if ((val & HIT_SELF) != 0)
			dire = 3;
		else
			dire = (val & HIT_SOUND) != 0 ? 4 : 0;
	}


	//converts the old dire value into HIT_ options
	private int convertDire() {
		int self = ld0 <= 0 && ld1 >= 0 ? HIT_SELF : 0;

		switch (dire) {
			case -1:
				return HIT_ALLY | self | HIT_SOUND;
			case 0:
				return 0;
			case 2:
				return HIT_ENEMY | HIT_ALLY | self | HIT_SOUND;
			case 3:
				return HIT_SELF | HIT_SOUND;
			case 4:
				return HIT_SOUND;
			default:
				return HIT_ENEMY | HIT_SOUND;
		}
	}

	@Override
	public Identifier<Music> getSound() {
		return sound;
	}

	@Override
	public int getSet() {
		return set;
	}

	@Override
	public int getLongPoint() {
		return ld1;
	}

	@Override
	public int getMove() {
		return move;
	}

	@Override
	public int getMoveTime() {
		return moveTime;
	}

	@Override
	public int getMoveEase() {
		return moveEase;
	}

	@Override
	public boolean getSPtrait() { return specialTrait; }

	@Override
	public Proc getProc() {
		if (ce.rep != this && ce.common)
			return ce.rep.getProc();
		return proc;
	}

	@Override
	public int getShortPoint() {
		return ld0;
	}

	@Override
	public int getTarget() {
		return targ;
	}

	@Override
	public boolean isRange() {
		return range;
	}

	@Override
	public int loopCount() {
		return count;
	}

	@Override
	public String toString() {
		return str;
	}

	protected int[] getAtkData() {
		return new int[] { atk, pre, 1, dire };
	}

	protected boolean isLD() {
		return ld0 > 0 || ld1 < 0;
	}

	@Override
	public boolean isOmni() {
		return ld0 * ld1 < 0 || (ld0 == 0 && ld1 > 0) || (ld0 < 0 && ld1 == 0);
	}

	public void inject(PackData.UserPack pack) { // // TODO: atkdatamodel.onInject cannot reliably get userpack at this time; this is done so procs properly apply on ALL attacks
		if (UserProfile.isOlderPack(pack, "0.7.4.1") && proc.WARP.prob > 0)
			proc.WARP.dis_1 = proc.WARP.dis_0;

		if ((UserProfile.isOlderPack(pack, "0.7.19.1") || proc.SUMMON.type.layer_type == null) && proc.SUMMON.prob > 0) {
			if (proc.SUMMON.min_layer == -1 && proc.SUMMON.max_layer == -1)
				proc.SUMMON.type.layer_type = CommonStatic.LayerType.ORIG;
			else
				proc.SUMMON.type.layer_type = CommonStatic.LayerType.SET;
		}
	}
}
