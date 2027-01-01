package common.battle.attack;

import common.battle.data.MaskAtk;
import common.battle.entity.AbEntity;
import common.battle.entity.Entity;
import common.util.BattleObj;
import common.util.unit.Trait;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public abstract class AttackAb extends BattleObj {

	public final int rawAtk, abi;
	public int atk;
	public final List<Trait> trait;
	public final AtkModelAb model;
	public final AttackAb origin;
	public final MaskAtk matk;
	public final Entity attacker;
	public final int layer;
	public final boolean isLongAtk, SPtr;
	public int duration;
	public boolean excludeRightEdge = false, isCounter = false;

	public int touch = TCH_N, dire, canon = -2, waveType = 0, volcType = 0;

	/**
	 * who is targeted through new dire, as a combination of the HIT_ENEMY, HIT_ALLY and HIT_SELF constants of {@link MaskAtk}.
	 * {@link #dire} is flipped for attacks which only assist allies, and 0 for attacks without targets
	 */
	public int hitMode = MaskAtk.HIT_ENEMY;

	protected final Proc proc;
	protected final List<AbEntity> capt = new ArrayList<>();
	public float sta, end;

	protected AttackAb(Entity attacker, AtkModelAb ent, int ATK, List<Trait> tr, int eab, Proc pro, float p0, float p1, MaskAtk matk, int layer, boolean isLongAtk, int time) {
		this.attacker = attacker;
		dire = ent.getDire();
		origin = this;
		model = ent;
		trait = tr;
		rawAtk = ATK;
		atk = rawAtk;
		proc = pro;
		abi = eab;
		sta = p0;
		end = p1;
		this.duration = time;
		this.matk = matk;
		this.layer = layer;
		this.isLongAtk = isLongAtk;
		SPtr = matk != null && matk.getSPtrait();
	}

	protected AttackAb(Entity attacker, AttackAb a, float STA, float END, boolean isLongAtk) {
		this.attacker = attacker;
		dire = a.dire;
		hitMode = a.hitMode;
		origin = a.origin;
		model = a.model;
		rawAtk = a.rawAtk;
		atk = rawAtk;
		abi = a.abi;
		trait = a.trait;
		proc = a.proc;
		touch = a.touch;
		canon = a.canon;
		sta = STA;
		end = END;
		this.duration = 1;
		this.matk = a.matk;
		this.layer = a.layer;
		this.isLongAtk = isLongAtk;
		SPtr = a.SPtr;
	}

	//hits of aura attacks (including their waves, surges and blasts) have no sound and no hit effect, because that would be really annoying
	public boolean isSilent() {
		return attacker != null && matk != null && matk == attacker.data.getAura();
	}
	//whether the attack has its sound turned off
	public boolean isMuted() {
		return matk != null && (matk.getHit() & MaskAtk.HIT_SOUND) == 0;
	}

	/**
	 * capture the entities
	 */
	public abstract void capture();

	/**
	 * apply this attack to the entities captured
	 */
	public abstract void excuse();

	public Proc getProc() {
		return proc;
	}

	protected void process() {
		duration--;
		for (AbEntity ae : capt) {
			if (ae instanceof Entity) {
				Entity e = (Entity) ae;
				Proc imus = e.getProc();
				boolean blocked = false;
				if (proc.KB.dis > 0 && imus.IMUKB.block != 0) {
					if (imus.IMUKB.block > 0)
						blocked = true;
					if (imus.IMUKB.block == 100)
						proc.KB.clear();
					else
						proc.KB.dis *= (100 - imus.IMUKB.block) / 100.0;
				}
				if (proc.SLOW.time > 0 && imus.IMUSLOW.block != 0) {
					if (imus.IMUSLOW.block > 0)
						blocked = true;
					if (imus.IMUSLOW.block == 100)
						proc.SLOW.clear();
					else
						proc.SLOW.time *= (100 - imus.IMUSLOW.block) / 100.0;
				}
				if (proc.STOP.time > 0 && imus.IMUSTOP.block != 0) {
					if (imus.IMUSTOP.block > 0)
						blocked = true;
					if (imus.IMUSTOP.block == 100)
						proc.STOP.clear();
					else
						proc.STOP.time *= (100 - imus.IMUSTOP.block) / 100.0;
				}
				if (proc.WEAK.time > 0 && Proc.checkSmartImu(proc.WEAK.mult - 100,imus.IMUWEAK.smartImu, imus.IMUWEAK.block > 0)) {
					if (imus.IMUWEAK.block > 0)
						blocked = true;
					if (imus.IMUWEAK.block == 100)
						proc.WEAK.clear();
					else
						proc.WEAK.time *= (100 - imus.IMUWEAK.block) / 100.0;
				}
				if (proc.WARP.time > 0 && imus.IMUWARP.block != 0) {
					if (imus.IMUWARP.block > 0)
						blocked = true;
					if (imus.IMUWARP.block == 100)
						proc.WARP.clear();
					else
						proc.WARP.time *= (100 - imus.IMUWARP.block) / 100.0;
				}
				if (proc.CURSE.time > 0 && imus.IMUCURSE.block != 0) {
					if (imus.IMUCURSE.block > 0)
						blocked = true;
					if (imus.IMUCURSE.block == 100)
						proc.CURSE.clear();
					else
						proc.CURSE.time *= (100 - imus.IMUCURSE.block) / 100.0;
				}
				if (proc.POIATK.mult != 0 && imus.IMUPOIATK.block != 0) {
					if (imus.IMUPOIATK.block > 0)
						blocked = true;
					if (imus.IMUPOIATK.block == 100)
						proc.POIATK.clear();
					else
						proc.POIATK.mult *= (100 - imus.IMUPOIATK.block) / 100.0;
				}
				if (proc.SUMMON.mult > 0 && imus.IMUSUMMON.block != 0) {
					if (imus.IMUSUMMON.block > 0)
						blocked = true;
					if (imus.IMUSUMMON.block == 100)
						proc.SUMMON.clear();
					else
						proc.SUMMON.mult *= (100 - imus.IMUSUMMON.block) / 100.0;
				}
				if (proc.CRIT.mult > 0 && imus.CRITI.block != 0) {
					if (imus.CRITI.block > 0)
						blocked = true;
					if (imus.CRITI.block == 100)
						proc.CRIT.clear();
					else
						proc.CRIT.mult *= (100 - imus.CRITI.block) / 100.0;
				}
				if (proc.POISON.damage != 0 && imus.IMUPOI.block != 0 && imus.IMUPOI.covers(proc.POISON.type.damage_type) && Proc.checkSmartImu(proc.POISON.damage, imus.IMUPOI.smartImu, imus.IMUPOI.block < 0)) {
					if (imus.IMUPOI.block > 0)
						blocked = true;
					if (imus.IMUPOI.block == 100)
						proc.POISON.clear();
					else
						proc.POISON.damage *= (100 - imus.IMUPOI.block) / 100.0;
				}
				if (proc.SEAL.time > 0 && imus.IMUSEAL.block != 0) {
					if (imus.IMUSEAL.block > 0)
						blocked = true;
					if (imus.IMUSEAL.block == 100)
						proc.SEAL.clear();
					else
						proc.SEAL.time *= (100 - imus.IMUSEAL.block) / 100.0;
				}
				if (proc.ARMOR.time > 0 && imus.IMUARMOR.block != 0 && Proc.checkSmartImu(proc.ARMOR.mult, imus.IMUARMOR.smartImu, imus.IMUARMOR.block < 0)) {
					if (imus.IMUARMOR.block > 0)
						blocked = true;
					if (imus.IMUARMOR.block == 100)
						proc.ARMOR.clear();
					else
						proc.ARMOR.time *= (100 - imus.IMUARMOR.block) / 100.0;
				}
				if (proc.SPEED.time > 0 && imus.IMUSPEED.block != 0) {
					boolean b;
					if (proc.SPEED.type != 2)
						b = imus.IMUSPEED.block < 0;
					else
						b = (e.data.getSpeed() > proc.SPEED.speed && imus.IMUSPEED.block > 0) || (e.data.getSpeed() < proc.SPEED.speed && imus.IMUSPEED.block < 0);

					if (Proc.checkSmartImu(proc.SPEED.speed, imus.IMUSPEED.smartImu, b)) {
						if (imus.IMUSPEED.block > 0)
							blocked = true;
						if (imus.IMUSPEED.block == 100)
							proc.SPEED.clear();
						else
							proc.SPEED.time *= (100 - imus.IMUSPEED.block) / 100.0;
					}
				}
				if (proc.DELAY.prob > 0 && Proc.checkSmartImu(proc.DELAY.strength, imus.IMUDELAY.smartImu, imus.IMUDELAY.block < 0)) {
					if (imus.IMUDELAY.block > 0)
						blocked = true;
					if (imus.IMUDELAY.block == 100)
						proc.DELAY.clear();
					else
						proc.DELAY.strength *= (100 - imus.IMUDELAY.block) / 100.0;
				}

				if (blocked)
					e.anim.getEff(STPWAVE);
			}
		}
	}

	public void notifyEntity(Consumer<Entity> notifier) {
		if (!isCounter && attacker != null) {
			notifier.accept(attacker);
		}
	}

	/**
	 * get the entities which are inside of the given range and can be hit by this attack, depending on its target mode
	 * @param d0 Start of the range
	 * @param d1 End of the range
	 * @return Entities that can be hit
	 */
	protected List<AbEntity> getTargetsInRange(float d0, float d1) {
		return getTargetsInRange(d0, d1, -1);
	}
	/**
	 * Get the entities which are inside of the given range and can be hit by this attack, depending on its target mode
	 * @param d0        Start of the range
	 * @param d1        End of the range
	 * @param blindSpot Size of the area in the middle of the range that can't be hit, negative value means there is no such area
	 * @return Entities that can be hit
	 */
	protected List<AbEntity> getTargetsInRange(float d0, float d1, float blindSpot) {
		if (hitMode == MaskAtk.HIT_ENEMY)
			return getSide(-dire, d0, d1, blindSpot);

		List<AbEntity> ans = new ArrayList<>();

		if (hitMode == 0)
			return ans;

		int own = model.getDire();

		if ((hitMode & MaskAtk.HIT_ENEMY) != 0)
			ans.addAll(getSide(-own, d0, d1, blindSpot));

		if ((hitMode & MaskAtk.HIT_ALLY) != 0)
			for (AbEntity ent : getSide(own, d0, d1, blindSpot))
				if (ent != attacker && !ans.contains(ent))
					ans.add(ent);

		if ((hitMode & MaskAtk.HIT_SELF) != 0 && attacker != null)
			if (this == origin || hitMode == MaskAtk.HIT_SELF || getSide(own, d0, d1, blindSpot).contains(attacker))
				ans.add(attacker);

		return ans;
	}

	private List<AbEntity> getSide(int side, float d0, float d1, float blindSpot) {
		return blindSpot < 0 ? model.b.inRange(touch, side, d0, d1, excludeRightEdge) : model.b.inRange(touch, side, d0, d1, excludeRightEdge, blindSpot);
	}
}
