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
		atks = new int[raw.length + 5];
		abis = new int[raw.length + 5];
		act = new int[raw.length + 5];
		acs = new BattleObj[raw.length + 5];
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
		if (data.getAtkModel(ind).getMove() != 0) {
			e.pos += data.getAtkModel(ind).getMove() * e.dire;
			e.lastPosition = e.pos;
		}
		if (data.getAtkModel(ind).getAltAbi() != 0)
			e.altAbi(data.getAtkModel(ind).getAltAbi());
		if (abis[ind] == 1) {
			if (getProc(ind).TIME.prob != 0 && getProc(ind).TIME.perform(b.r)) {
				if (getProc(ind).TIME.intensity > 0) {
					b.temp_s_stop = Math.max(b.temp_s_stop, getProc(ind).TIME.time);
					b.temp_inten = getProc(ind).TIME.intensity;
				} else {
					b.sn_temp_stop = Math.max(b.sn_temp_stop, getProc(ind).TIME.time);
					b.temp_n_inten = (float)Math.abs(getProc(ind).TIME.intensity) / b.sn_temp_stop;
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

	protected void setProc(int ind, Proc proc) {
		String[] par = {
				"CRIT", "WAVE", "KB", "WARP", "STOP", "SLOW", "WEAK", "POISON", "MOVEWAVE", "CURSE", "SNIPER",
				"BOSS", "SEAL", "BREAK", "SUMMON", "SATK", "POIATK", "VOLC", "ARMOR", "SPEED", "LETHARGY", "MINIWAVE", "SHIELDBREAK",
				"MINIVOLC", "METALKILL", "BLAST", "DELAY"
		};

		for (String s0 : par)
			if (getProc(ind).get(s0).perform(b.r))
				if (s0.equals("SUMMON")) {
					SUMMON sprc = getProc(ind).SUMMON;
					SUMMON.TYPE conf = sprc.type;
					if (!conf.on_hit && !conf.on_kill)
						summon(sprc, e, acs[ind],0);
					else
						proc.SUMMON.set(sprc);
				} else
					proc.get(s0).set(getProc(ind).get(s0));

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
