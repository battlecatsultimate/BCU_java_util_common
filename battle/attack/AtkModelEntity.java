package common.battle.attack;

import common.battle.CameraMove;
import common.battle.InfoText;
import common.battle.data.*;
import common.battle.entity.EEnemy;
import common.battle.entity.EUnit;
import common.battle.entity.Entity;
import common.util.BattleObj;
import common.util.Data;
import common.util.Data.Proc.CAMERA;
import common.util.Data.Proc.SUMMON;
import common.util.Data.Proc.TEXT;
import common.util.stage.StageLimit;
import common.util.unit.Level;

public abstract class AtkModelEntity extends AtkModelAb {

	/**
	 * @param e The entity
	 * @param d0 Level multiplication for EUnit, Magnification for EEnemy
	 * @return returns AtkModelEntity with specified magnification values
	 */
	public static AtkModelEntity getEnemyAtk(Entity e, float d0) {
		if (e instanceof EEnemy) {
			EEnemy ee = (EEnemy) e;
			return new AtkModelEnemy(ee, d0);
		}
		return null;
	}

	public static AtkModelEntity getUnitAtk(Entity e, float treasure, float level, PCoin pcoin, Level lv) {
		if(!(e instanceof EUnit))
			return null;

		return new AtkModelUnit(e, treasure, level, pcoin, lv);
	}

	//texts of text abilities that can be on the screen at once
	private static final int MAX_INFO_TEXT = 64;

	protected final MaskEntity data;
	public final Entity e;
	protected final int[] atks, abis, act;
	protected final BattleObj[] acs;
	private final Proc[] sealed;

	protected AtkModelEntity(Entity ent, float d0, float d1) { // enemy
		super(ent.basis);
		e = ent;
		data = e.data;
		int[][] raw = data.rawAtkData();
		atks = new int[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		abis = new int[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		act = new int[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		acs = new BattleObj[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		for (int i = 0; i < raw.length; i++) {
			atks[i] = (int) (Math.round(raw[i][0] * d0) * d1);
			abis[i] = raw[i][2];
			act[i] = data.getAtkModel(i).loopCount();
			acs[i] = new BattleObj();
		}
		setExtraAtks(raw, d0);
		sealed = new Proc[data.getAtkCount()];
		for (int i = 0; i < sealed.length; i++) {
			sealed[i] = Proc.blank();
			if (data.getAtkModel(i).getProc() != null)
				sealed[i].MOVEWAVE.set(data.getAtkModel(i).getProc().MOVEWAVE);
		}
	}

	protected AtkModelEntity(Entity ent, float d0, float d1, PCoin pc, Level lv) { // cat
		super(ent.basis);
		e = ent;
		data = e.data;
		int[][] raw = data.rawAtkData();
		atks = new int[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		abis = new int[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		act = new int[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		acs = new BattleObj[raw.length + CustomEntity.SPECIAL_ATTACK_COUNT];
		for (int i = 0; i < raw.length; i++) {
			atks[i] = (int) (Math.round(raw[i][0] * d1) * d0);
			double com = StageLimit.isComboBanned(e.basis.est.lim, Data.C_ATK) ? 1.0 : (1 + ent.basis.b.getInc(Data.C_ATK, ((MaskUnit) data).getPack().unit) * 0.01);

			if (pc != null && lv != null && lv.getTalents().length == pc.max.length)
				atks[i] = (int) Math.round((int) (pc.getAtkMultiplication(lv.getTalents()) * atks[i]) * com);
			else
				atks[i] = (int) Math.round(atks[i] * com);
			abis[i] = raw[i][2];
			act[i] = data.getAtkModel(i).loopCount();
			acs[i] = new BattleObj();
		}
		setExtraAtks(raw, d0);

		AtkDataModel aura = data.getAura();
		if (aura != null) {
			int ind = raw.length + 7;
			atks[ind] = (int) (Math.round(aura.atk * d1) * d0);
			double com = StageLimit.isComboBanned(e.basis.est.lim, Data.C_ATK) ? 1.0 : (1 + ent.basis.b.getInc(Data.C_ATK, ((MaskUnit) data).getPack().unit) * 0.01);

			if (pc != null && lv != null && lv.getTalents().length == pc.max.length)
				atks[ind] = (int) Math.round((int) (pc.getAtkMultiplication(lv.getTalents()) * atks[ind]) * com);
			else
				atks[ind] = (int) Math.round(atks[ind] * com);
		}

		sealed = new Proc[data.getAtkCount()];
		for (int i = 0; i < sealed.length; i++) {
			sealed[i] = Proc.blank();
			if (data.getAtkModel(i).getProc() != null) {
				sealed[i].MOVEWAVE.set(data.getAtkModel(i).getProc().MOVEWAVE);
			}
		}
	}

	public void setExtraAtks(int[][] raw, float d0) {
		for(int i = 0; i < CustomEntity.SPECIAL_ATTACK_COUNT; i++) {
			MaskAtk model = data.getAtkModel(raw.length + i);

			if (model instanceof AtkDataModel) {
				atks[raw.length + i] = (int) (((AtkDataModel) model).atk * d0);
				abis[raw.length + i] = 1;
				acs[raw.length + i] = new BattleObj();
				act[raw.length + i] = model.loopCount();
			}
		}
	}

	@Override
	public int getAbi() {
		return e.getAbi();
	}

	/**
	 * get the attack, for display only
	 */
	public int getAtk() {
		int[][] raw = data.rawAtkData();
		int[] sets = data.getAtkSets();
		int[] weights = data.getAtkSetWeights();
		long sum = 0, total = 0;

		for (int s = 0; s < sets.length; s++) {
			int ans = 0, temp = 0, c = 1;

			for (int i : data.getAtkIndexes(sets[s]))
				if (raw[i][1] > 0) {
					ans += temp / c;
					temp = data.getAtkModel(i).hitsOpponents() ? atks[i] : 0;
					c = 1;
				} else {
					temp += data.getAtkModel(i).hitsOpponents() ? atks[i] : 0;
					c++;
				}
			ans += temp / c;

			sum += (long) ans * weights[s];
			total += weights[s];
		}

		return (int) (sum / Math.max(1, total));
	}

	/**
	 * generate attack entity
	 */
	public final AttackAb getAttack(int ind) {
		if (act[ind] == 0)
			return null;
		act[ind]--;
		Proc proc = Proc.blank();
		int atk = getAttack(ind, proc);
		float[] ints = inRange(ind);
		return new AttackSimple(e, this, atk, e.traits, getAbi(), proc, ints[0], ints[1], e.data.getAtkModel(ind), e.currentLayer, data.isLD(ind) || data.isOmni(ind), ind);
	}

	/**
	 * Generate death surge when this entity is killed and the surge procs
	 */
	public void getDeathSurge(int d) {
		if ((d & 1) > 0) {
			Proc p = Proc.blank();
			int atk = getAttack(0, p);
			AttackSimple as = new AttackSimple(e, this, atk, e.traits, getAbi(), p, 0, 0, e.data.getAtkModel(0), 0, false);
			Proc.VOLC ds = e.getProc().DEATHSURGE;
			int addp = ds.dis_0 + (int) (b.r.nextFloat() * (ds.dis_1 - ds.dis_0));
			float p0 = getPos() + getDire() * addp;
			float sta = p0 + (getDire() == 1 ? W_VOLC_PIERCE : W_VOLC_INNER);
			float end = p0 - (getDire() == 1 ? W_VOLC_INNER : W_VOLC_PIERCE);
			new ContVolcano(new AttackVolcano(e, as, sta, end, Data.WT_VOLC | Data.WT_SOUL), p0, e.currentLayer, ds.time, ds.dis_0, ds.dis_1, 0);
		}
		if ((d & 2) > 0) {
			Proc p = Proc.blank();
			int atk = getAttack(0, p);
			AttackSimple as = new AttackSimple(e, this, atk, e.traits, getAbi(), p, 0, 0, e.data.getAtkModel(0), 0, false);
			Proc.MINIVOLC ds = e.getProc().MINIDEATHSURGE;
			int addp = ds.dis_0 + (int) (b.r.nextFloat() * (ds.dis_1 - ds.dis_0));
			float p0 = getPos() + getDire() * addp;
			float sta = p0 + (getDire() == 1 ? W_VOLC_PIERCE : W_VOLC_INNER);
			float end = p0 - (getDire() == 1 ? W_VOLC_INNER : W_VOLC_PIERCE);
			new ContVolcano(new AttackVolcano(e, as, sta, end, Data.WT_MIVC | Data.WT_SOUL), p0, e.currentLayer, ds.time, ds.dis_0, ds.dis_1, 0);
		}
	}

	@Override
	public int getDire() {
		return e.dire;
	}

	@Override
	public float getPos() {
		return e.pos;
	}

	/**
	 * get the attack box for nth attack
	 */
	public float[] inRange(int ind) {
		int dire = e.dire;
		float d0, d1;
		d0 = d1 = e.pos;
		if (!data.isLD(ind) && !data.isOmni(ind)) {
			d0 += data.getRange() * dire;
			d1 -= data.getWidth() * dire;
		} else {
			d0 += data.getAtkModel(ind).getShortPoint() * dire;
			d1 += data.getAtkModel(ind).getLongPoint() * dire;
		}
		return new float[] { d0, d1 };
	}

	@Override
	public void invokeLater(AttackAb atk, Entity e) {
		SUMMON proc = atk.getProc().SUMMON;
		if (proc.exists()) {
			SUMMON.TYPE conf = proc.type;
			if (conf.on_hit || (conf.on_kill && e.health <= 0)) {
				int rst = e.getProc().IMUSUMMON.mult;
				summon(proc, e, e, rst);
			}
		}

		TEXT text = atk.getProc().TEXT;
		if (text.exists() && text.type.on_hit)
			showText(text, e);

		CAMERA camera = atk.getProc().CAMERA;
		if (camera.exists() && camera.type.on_hit)
			moveCamera(camera, e);
	}

	/**
	 * starts the camera movement of a camera ability
	 * @param camera the ability
	 * @param target the entity which got hit, null if the ability isn't triggered by a hit
	 */
	private void moveCamera(CAMERA camera, Entity target) {
		Entity follow = null;

		if (camera.parent == CameraMove.ATTACKER)
			follow = this.e;
		else if (camera.parent == CameraMove.TARGET)
			follow = target == null ? this.e : target;

		b.camera = new CameraMove(camera.parent, follow, camera.x, camera.y, camera.zoom, camera.speed, camera.time, camera.type.lock, camera.type.go_back);
	}
	/**
	 * shows the text of a text ability
	 * @param text the ability
	 * @param target the entity which got hit, null if the ability isn't triggered by a hit
	 */
	private void showText(TEXT text, Entity target) {
		if (text.text == null || text.text.isEmpty() || b.infoTexts.size() >= MAX_INFO_TEXT)
			return;

		Entity parent = null;

		if (text.parent == 1)
			parent = this.e;
		else if (text.parent == 2)
			parent = target == null ? this.e : target;

		int size = text.size > 0 ? text.size : 100;
		int time = text.time > 0 ? text.time : InfoText.DEF_TIME;

		int color = InfoText.parseColor(text.color);

		b.infoTexts.add(new InfoText(text.text, text.x, text.y, parent, size / 100f, time, text.fade_in, text.fade_out, text.type.typewriter, color < 0 ? InfoText.DEF_COLOR : color, text.type.default_font));
	}

	/**
	 * get the collide box bound
	 */
	public float[] touchRange() {
		int dire = e.dire;
		float d0, d1;
		d0 = d1 = e.pos;
		d0 += data.getRange() * dire;
		d1 -= data.getWidth() * dire;
		return new float[] { d0, d1 };
	}

	protected void extraAtk(int ind) {
		MaskAtk atk = data.getAtkModel(ind);
		if (atk.getMove() != 0)
			e.startMove(atk.getMove(), atk.getMoveTime(), atk.getMoveEase());
		if (data.getAtkModel(ind).getAltAbi() != 0)
			e.altAbi(data.getAtkModel(ind).getAltAbi());
		if (abis[ind] == 1) {
			Proc src = interfere(getProc(ind));

			if (src.TIME.prob != 0 && src.TIME.perform(b.r)) {
				if (src.TIME.intensity > 0) {
					b.temp_s_stop = Math.max(b.temp_s_stop, src.TIME.time);
					b.temp_inten = src.TIME.intensity;
				} else {
					b.sn_temp_stop = Math.max(b.sn_temp_stop, src.TIME.time);
					b.temp_n_inten = (float)Math.abs(src.TIME.intensity) / b.sn_temp_stop;
				}
			}
			if (getProc(ind).THEME.prob != 0 && getProc(ind).THEME.perform(b.r))
				b.changeTheme(getProc(ind).THEME);
			if (getProc(ind).TEXT.prob != 0 && !getProc(ind).TEXT.type.on_hit && getProc(ind).TEXT.perform(b.r))
				showText(getProc(ind).TEXT, null);
			if (getProc(ind).CAMERA.prob != 0 && !getProc(ind).CAMERA.type.on_hit && getProc(ind).CAMERA.perform(b.r))
				moveCamera(getProc(ind).CAMERA, null);
		}
	}

	protected abstract int getAttack(int ind, Proc proc);

	@Override
	protected int getLayer() {
		return e.currentLayer;
	}

	public Proc getProc(int ind) {
		if (e.status[P_SEAL][0] > 0 && ind < sealed.length)
			return sealed[ind];
		return data.getAtkModel(ind).getProc();
	}

	/**
	 * improves the chance and duration of procs of an attack with the "interference" ability of the entity
	 * @return the proc after the improvement, which is a copy of something that gets improved
	 */
	private Proc interfere(Proc base) {
		Proc.INTERFERENCE inf = e.getProc().INTERFERENCE;

		if (base == null || e.status[P_INTERFERENCE][0] == 0 || !inf.exists() || (inf.chance == 0 && inf.time == 0))
			return base;

		Proc ans = base.clone();

		if (inf.target == -1)
			for (int id : INTERFERENCE_TARGETS)
				improve(ans, id, inf.chance, inf.time);
		else if (inf.target == -2)
			for (int id : INTERFERENCE_OFFICIAL)
				improve(ans, id, inf.chance, inf.time);
		else
			improve(ans, inf.target, inf.chance, inf.time);

		return ans;
	}

	//adds chance and duration if the effect has one. to a proc of the copy of an attack (includes custom abilities)
	private static void improve(Proc p, int id, int chance, int time) {
		switch (id) {
			case P_KB:
				if (p.KB.prob > 0 && time != 0)
					p.KB.time = (p.KB.time > 0 ? p.KB.time : KB_TIME[INT_KB]) + time;

				p.KB.prob = addChance(p.KB.prob, chance);
				break;
			case P_STOP:
				p.STOP.time = addTime(p.STOP.prob, p.STOP.time, time);
				p.STOP.prob = addChance(p.STOP.prob, chance);
				break;
			case P_SLOW:
				p.SLOW.time = addTime(p.SLOW.prob, p.SLOW.time, time);
				p.SLOW.prob = addChance(p.SLOW.prob, chance);
				break;
			case P_WEAK:
				p.WEAK.time = addTime(p.WEAK.prob, p.WEAK.time, time);
				p.WEAK.prob = addChance(p.WEAK.prob, chance);
				break;
			case P_WARP:
				p.WARP.time = addTime(p.WARP.prob, p.WARP.time, time);
				p.WARP.prob = addChance(p.WARP.prob, chance);
				break;
			case P_CURSE:
				p.CURSE.time = addTime(p.CURSE.prob, p.CURSE.time, time);
				p.CURSE.prob = addChance(p.CURSE.prob, chance);
				break;
			case P_SEAL:
				p.SEAL.time = addTime(p.SEAL.prob, p.SEAL.time, time);
				p.SEAL.prob = addChance(p.SEAL.prob, chance);
				break;
			case P_POISON:
				p.POISON.time = addTime(p.POISON.prob, p.POISON.time, time);
				p.POISON.prob = addChance(p.POISON.prob, chance);
				break;
			case P_ARMOR:
				p.ARMOR.time = addTime(p.ARMOR.prob, p.ARMOR.time, time);
				p.ARMOR.prob = addChance(p.ARMOR.prob, chance);
				break;
			case P_SPEED:
				p.SPEED.time = addTime(p.SPEED.prob, p.SPEED.time, time);
				p.SPEED.prob = addChance(p.SPEED.prob, chance);
				break;
			case P_LETHARGY:
				p.LETHARGY.time = addTime(p.LETHARGY.prob, p.LETHARGY.time, time);
				p.LETHARGY.prob = addChance(p.LETHARGY.prob, chance);
				break;
			// effects below only have a chance which can be improved
			case P_CRIT:
				p.CRIT.prob = addChance(p.CRIT.prob, chance);
				break;
			case P_WAVE:
				p.WAVE.prob = addChance(p.WAVE.prob, chance);
				break;
			case P_MINIWAVE:
				p.MINIWAVE.prob = addChance(p.MINIWAVE.prob, chance);
				break;
			case P_VOLC:
				p.VOLC.prob = addChance(p.VOLC.prob, chance);
				break;
			case P_MINIVOLC:
				p.MINIVOLC.prob = addChance(p.MINIVOLC.prob, chance);
				break;
			case P_BLAST:
				p.BLAST.prob = addChance(p.BLAST.prob, chance);
				break;
			case P_BREAK:
				p.BREAK.prob = addChance(p.BREAK.prob, chance);
				break;
			case P_SHIELDBREAK:
				p.SHIELDBREAK.prob = addChance(p.SHIELDBREAK.prob, chance);
				break;
			case P_SATK:
				p.SATK.prob = addChance(p.SATK.prob, chance);
				break;
			case P_POIATK:
				p.POIATK.prob = addChance(p.POIATK.prob, chance);
				break;
			case P_SNIPER:
				p.SNIPER.prob = addChance(p.SNIPER.prob, chance);
				break;
			case P_BOSS:
				p.BOSS.prob = addChance(p.BOSS.prob, chance);
				break;
			case P_TIME:
				p.TIME.prob = addChance(p.TIME.prob, chance);
				break;
			case P_DELAY:
				p.DELAY.prob = addChance(p.DELAY.prob, chance);
				break;
			case P_PAINT:
				p.PAINT.time = addTime(p.PAINT.prob, p.PAINT.time, time);
				p.PAINT.prob = addChance(p.PAINT.prob, chance);
				break;
			default:
				break;
		}
	}

	//procs which the attack doesn't have, so a chance of 0
	private static int addChance(int prob, int add) {
		return prob > 0 ? Math.min(100, prob + add) : prob;
	}

	private static int addTime(int prob, int time, int add) {
		return prob > 0 && time > 0 ? time + add : time;
	}

	protected void setProc(int ind, Proc proc) {
		String[] par = {
				"CRIT", "WAVE", "KB", "WARP", "STOP", "SLOW", "WEAK", "POISON", "MOVEWAVE", "CURSE", "SNIPER",
				"BOSS", "SEAL", "BREAK", "SUMMON", "SATK", "POIATK", "VOLC", "ARMOR", "SPEED", "LETHARGY", "MINIWAVE", "SHIELDBREAK",
				"MINIVOLC", "METALKILL", "BLAST", "DELAY", "PAINT"
		};

		Proc src = interfere(getProc(ind));

		for (String s0 : par)
			if (src.get(s0).perform(b.r))
				if (s0.equals("SUMMON")) {
					SUMMON sprc = src.SUMMON;
					SUMMON.TYPE conf = sprc.type;
					if (!conf.on_hit && !conf.on_kill)
						summon(sprc, e, acs[ind],0);
					else
						proc.SUMMON.set(sprc);
				} else
					proc.get(s0).set(src.get(s0));

		if (getProc(ind).TEXT.prob != 0 && getProc(ind).TEXT.type.on_hit && getProc(ind).TEXT.perform(b.r))
			proc.TEXT.set(getProc(ind).TEXT);

		if (getProc(ind).CAMERA.prob != 0 && getProc(ind).CAMERA.type.on_hit && getProc(ind).CAMERA.perform(b.r))
			proc.CAMERA.set(getProc(ind).CAMERA);

		if (data instanceof CustomEntity)
			for (int b : BCShareable) proc.getArr(b).set(getProc(ind).getArr(b));

		if (proc.CRIT.exists() && proc.CRIT.mult == 0)
			proc.CRIT.mult = 200;
		if (proc.KB.exists() && proc.KB.dis == 0)
			proc.KB.dis = KB_DIS[INT_KB];
		if (proc.KB.exists() && proc.KB.time == 0)
			proc.KB.time = KB_TIME[INT_KB];
		if (proc.MINIWAVE.exists() && proc.MINIWAVE.multi == 0)
			proc.MINIWAVE.multi = 20;
		if (proc.MINIVOLC.exists() && proc.MINIVOLC.mult == 0)
			proc.MINIVOLC.mult = 20;
	}

	protected abstract void summon(SUMMON sprc, Entity ent, Object acs, int resist);

}
