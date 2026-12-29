package common.battle.data;

import common.io.json.JsonClass;
import common.io.json.JsonClass.NoTag;
import common.io.json.JsonDecoder;
import common.io.json.JsonField;
import common.io.json.JsonField.GenType;
import common.pack.Identifier;
import common.util.Data;
import common.util.unit.AbEnemy;
import common.util.unit.Unit;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@JsonClass(noTag = NoTag.LOAD)
public abstract class CustomEntity extends DataEntity {

	public static int SPECIAL_ATTACK_COUNT = 8;

	@JsonField(gen = GenType.GEN)
	public AtkDataModel rev, res, bur, resu, revi, glas, cntr, aura; // special attacks

	@JsonField(gen = GenType.GEN)
	public AtkDataModel rep; // common

	@JsonField(gen = GenType.GEN, usePool = true)
	public AtkDataModel[] atks;

	public int tba, base, touch = TCH_N;

	//Weights of the attack sets, sets which aren't in this array have a weight of 1
	public int[] setWeights = null;
	/**
	 * If {@code true}, instead of random chance, the weight value is used to determine how many times
	 * a set is used before it moves onto the next.
	 */
	public boolean setSequence = false;
	public boolean common = true, kbBounce = true, bossBounce = true;

	/**
	 * This field is used to filter all the procs of units if common is false,
	 * Also used for counter
	 */
	@JsonField(block = true)
	private Proc all;

	@Override
	public int allAtk() {
		int[] sets = getAtkSets();
		int[] weights = getAtkSetWeights();
		long ans = 0, total = 0;

		for (int i = 0; i < sets.length; i++) {
			ans += (long) allAtk(sets[i]) * weights[i];
			total += weights[i];
		}

		return (int) (ans / Math.max(1, total));
	}

	//Get the damage of one attack set
	private int allAtk(int set) {
		int ans = 0, temp = 0, c = 1;
		for (int ind : getAtkIndexes(set)) {
			AtkDataModel adm = atks[ind];

			if (adm.pre > 0) {
				ans += temp / c;
				temp = adm.hitsOpponents() ? adm.atk : 0;
				c = 1;
			} else {
				temp += adm.hitsOpponents() ? adm.atk : 0;
				c++;
			}
		}
		ans += temp / c;
		return ans;
	}

	@Override
	public int getAtkSetCount() {
		int ans = 1;

		for (AtkDataModel adm : atks)
			ans = Math.max(ans, adm.set + 1);

		return ans;
	}

	@Override
	public int getAtkSetWeight(int set) {
		if (setWeights == null || set < 0 || set >= setWeights.length)
			return 1;

		return Math.max(0, setWeights[set]);
	}

	@Override
	public boolean isAtkSetSequence() {
		return setSequence;
	}

	/**
	 * Updates the procs in all and initializes if it is null
	 */
	public void updateAllProc() {
		all = Proc.blank();
		for (int i = 0; i < Data.PROC_TOT; i++) {
			if (Data.procSharable[i]) {
				all.getArr(i).set(getProc().getArr(i));
			} else
				for (AtkDataModel adm : atks)
					if (!all.getArr(i).exists())
						all.getArr(i).set(adm.proc.getArr(i));
		}
	}

	/**
	 * Gets all procs for units without common proc
	 */
	@Override
	public Proc getAllProc() {
		if (common)
			return getProc();
		if (all == null)
			updateAllProc();
		return all;
	}

	@Override
	public int getAtkCount() {
		return atks.length;
	}

	@Override
	public MaskAtk getAtkModel(int ind) {
		if (ind < atks.length)
			return atks[ind];
		if (ind == atks.length)
			return rev;
		if (ind == atks.length + 1)
			return res;
		if (ind == atks.length + 2)
			return bur;
		if (ind == atks.length + 3)
			return resu;
		if (ind == atks.length + 4)
			return revi;
		if (ind == atks.length + 5)
			return glas;
		if (ind == atks.length + 6)
			return cntr;
		if (ind == atks.length + 7)
			return aura;

		return null;
	}

	@Override
	public MaskAtk[] getAtks() {
		return atks;
	}

	public String getAvailable(String str) {
		while (contains(str))
			str += "'";

		return str;
	}

	@Override
	public int getItv() {
		int[] sets = getAtkSets();
		int[] weights = getAtkSetWeights();
		long ans = 0, total = 0;

		for (int i = 0; i < sets.length; i++) {
			int longPre = 0;
			for (int ind : getAtkIndexes(sets[i]))
				longPre += atks[ind].pre;

			ans += (long) (longPre + Math.max(getTBA() - 1, getPost(sets[i]))) * weights[i];
			total += weights[i];
		}

		return (int) (ans / Math.max(1, total));
	}

	@Override
	public int getPost() {
		return getPost(getAtkSets()[0]);
	}

	/**
	 * Get the time between the last hit and the end of the attack animation of an attack set
	 */
	public int getPost(int set) {
		int ans = getAnimLen(set);
		for (int ind : getAtkIndexes(set))
			ans -= atks[ind].pre;
		return ans;
	}

	@Override
	public Proc getProc() {
		return rep.getProc();
	}

	@Override
	public MaskAtk getRepAtk() {
		return rep;
	}

	@Override
	public AtkDataModel getResurrection() {
		return res;
	}

	@Override
	public AtkDataModel getRevenge() {
		return rev;
	}

	@Override
	public AtkDataModel getCounter() { return cntr; }

	@Override
	public AtkDataModel getGouge() {
		return bur;
	}

	@Override
	public AtkDataModel getResurface() {
		return resu;
	}

	@Override
	public AtkDataModel getRevive() {
		return revi;
	}

	@Override
	public AtkDataModel getGlass() {
		return glas;
	}

	@Override
	public AtkDataModel getAura() {
		return aura;
	}

	@Override
	public int getTBA() {
		return Math.abs(tba);
	}
	@Override
	public int getRealTBA() {
		return tba;
	}

	@Override
	public int getTouch() {
		return touch;
	}

	public void importData(MaskEntity src) {
		hp = src.getHp();
		hb = src.getHb();
		speed = src.getSpeed();
		range = src.getRange();
		abi = src.getAbi();
		loop = src.getAtkLoop();
		width = src.getWidth();
		tba = src.getTBA();
		touch = src.getTouch();
		death = src.getDeathAnim();
		will = src.getWill();
		if (src instanceof CustomEntity) {
			importData$1((CustomEntity) src);
			return;
		}

		base = src.touchBase();
		common = ((DefaultData)src).isCommon();
		kbBounce = true;
		bossBounce = true;
		rep = new AtkDataModel(this);
		rep.proc = src.getRepAtk().getProc().clone();
		int m = src.getAtkCount();
		atks = new AtkDataModel[m];
		for (int i = 0; i < m; i++) {
			atks[i] = new AtkDataModel(this, src, i);
			for (int j : BCShareable)
				atks[i].proc.getArr(j).set(src.getProc().getArr(j));
		}
	}

	@Override
	public boolean isLD() {
		boolean ans = false;
		for (AtkDataModel adm : atks)
			ans |= adm.isLD();
		if (getRevenge() != null)
			ans |= getRevenge().isLD();
		if (getResurrection() != null)
			ans |= getResurrection().isLD();
		if (getGouge() != null)
			ans |= getGouge().isLD();
		if (getResurface() != null)
			ans |= getResurface().isLD();
		if (getRevive() != null)
			ans |= getRevive().isLD();
		if (getGlass() != null)
			ans |= getGlass().isLD();
		if (getAura() != null)
			ans |= getAura().isLD();
		return ans;
	}

	/**
	 * Returns if a specific attack is LD,
	 * used to handle LD units that have an attack that isn't LD properly
	 * @param ind The attack to get.
	 */
	@Override
	public boolean isLD(int ind) {
		AtkDataModel model = (AtkDataModel) getAtkModel(ind);
		return model.isLD();
	}

	@Override
	public boolean isOmni() {
		boolean ans = false;
		for (AtkDataModel adm : atks)
			ans |= adm.isOmni();
		if(getRevenge() != null)
			ans |= getRevenge().isOmni();
		if(getResurrection() != null)
			ans |= getResurrection().isOmni();
		if(getGouge() != null)
			ans |= getGouge().isOmni();
		if(getResurface() != null)
			ans |= getResurface().isOmni();
		if(getRevive() != null)
			ans |= getRevive().isOmni();
		if (getGlass() != null)
			ans |= getGlass().isOmni();
		if (getAura() != null)
			ans |= getAura().isOmni();
		return ans;
	}

	/**
	 * Returns if a specific attack is Omni,
	 * used to handle Omni units that have an attack that lacks omni properly
	 * @param ind The attack to get.
	 */
	@Override
	public boolean isOmni(int ind) {
		AtkDataModel model = (AtkDataModel) getAtkModel(ind);
		return model.isOmni();
	}

	@Override
	public boolean isRange() {
		for (AtkDataModel adm : atks)
			if (adm.range)
				return true;
		return false;
	}

	@Override
	public int[][] rawAtkData() {
		int[][] ans = new int[atks.length][];
		for (int i = 0; i < atks.length; i++)
			ans[i] = atks[i].getAtkData();
		return ans;
	}

	@Override
	public int touchBase() {
		return base == 0 ? range : base;
	}

	private boolean contains(String str) {
		if (atks == null || atks.length == 0)
			return false;
		for (AtkDataModel adm : atks)
			if (adm != null && adm.str.equals(str))
				return true;
		return false;
	}

	private void importData$1(CustomEntity ce) {
		base = ce.base;
		common = ce.common;
		kbBounce = ce.kbBounce;
		bossBounce = ce.bossBounce;
		setWeights = ce.setWeights == null ? null : ce.setWeights.clone();
		setSequence = ce.setSequence;

		rep = new AtkDataModel(this, ce.rep);
		rev = ce.rev != null ? new AtkDataModel(this, ce.rev) : null;
		res = ce.res != null ? new AtkDataModel(this, ce.res) : null;
		cntr = ce.cntr != null ? new AtkDataModel(this, ce.cntr) : null;
		bur = ce.bur != null ? new AtkDataModel(this, ce.bur) : null;
		resu = ce.resu != null ? new AtkDataModel(this, ce.resu) : null;
		revi = ce.revi != null ? new AtkDataModel(this, ce.revi) : null;
		glas = ce.glas != null ? new AtkDataModel(this, ce.glas) : null;
		aura = ce.aura != null ? new AtkDataModel(this, ce.aura) : null;

		List<AtkDataModel> temp = new ArrayList<>();
		List<AtkDataModel> tnew = new ArrayList<>();
		int[] inds = new int[ce.atks.length];
		for (int i = 0; i < ce.atks.length; i++) {
			if (!temp.contains(ce.atks[i])) {
				temp.add(ce.atks[i]);
				tnew.add(new AtkDataModel(this, ce.atks[i]));
			}
			inds[i] = temp.indexOf(ce.atks[i]);
		}
		atks = new AtkDataModel[ce.atks.length];
		for (int i = 0; i < atks.length; i++)
			atks[i] = tnew.get(inds[i]);
	}

	@JsonDecoder.OnInjected
	public void onInjected() {
		for (int i = 0; i < traits.size(); i++)
			if (traits.get(i) == null) {
				traits.remove(i);
				i--;
			}
	}

	@Override
	public Set<AbEnemy> getEnemySummon() {
		Set<AbEnemy> ans = new TreeSet<>();
		if (common) {
			if (rep.proc.SUMMON.prob > 0 && (rep.proc.SUMMON.id == null || AbEnemy.class.isAssignableFrom(rep.proc.SUMMON.id.cls)))
				ans.add(Identifier.getOr(rep.proc.SUMMON.id, AbEnemy.class));
		} else
			for (AtkDataModel adm : atks)
				if (adm.proc.SUMMON.prob > 0 && (adm.proc.SUMMON.id == null || AbEnemy.class.isAssignableFrom(adm.proc.SUMMON.id.cls)))
					ans.add(Identifier.getOr(adm.proc.SUMMON.id, AbEnemy.class));
		return ans;
	}

	@Override
	public Set<Unit> getUnitSummon() {
		Set<Unit> ans = new TreeSet<>();
		if (common) {
			if (rep.proc.SUMMON.prob > 0 && (rep.proc.SUMMON.id == null || Unit.class.isAssignableFrom(rep.proc.SUMMON.id.cls)))
				ans.add(Identifier.getOr(rep.proc.SUMMON.id, Unit.class));
		} else
			for (AtkDataModel adm : atks)
				if (adm.proc.SUMMON.prob > 0 && (adm.proc.SUMMON.id == null || Unit.class.isAssignableFrom(adm.proc.SUMMON.id.cls)))
					ans.add(Identifier.getOr(adm.proc.SUMMON.id, Unit.class));
		return ans;
	}
}
