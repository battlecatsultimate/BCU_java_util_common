package common.battle.data;

import common.pack.Identifier;
import common.util.Animable;
import common.util.BattleStatic;
import common.util.Data;
import common.util.Data.Proc;
import common.util.anim.AnimU;
import common.util.anim.AnimU.UType;
import common.util.pack.Soul;
import common.util.unit.AbEnemy;
import common.util.unit.Trait;
import common.util.unit.Unit;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public interface MaskEntity extends BattleStatic {

	int allAtk();

	int getAbi();

	Proc getAllProc();

	/**
	 * get the attack animation length
	 */
	default int getAnimLen() {
		return getAnimLen(0);
	}
	/**
	 * get the length of the attack animation of an attack set
	 * @param set Attack set
	 */
	default int getAnimLen(int set) {
		return getPack().anim.getAtkLen(set);
	}
	//amount of attack sets in this data.
	default int getAtkSetCount() {
		return 1;
	}
	//weight of an attack set. or how many times an attack set is used, if the other option which i didnt add yet is used
	default int getAtkSetWeight(int set) {
		return 1;
	}
	//Whether attack sets are used in order instead of choosing a random set by weight
	default boolean isAtkSetSequence() {
		return false;
	}
	/**
	 * Get the indexes of all attacks that belong to an attack set
	 * @param set Attack set
	 */
	default int[] getAtkIndexes(int set) {
		int[] temp = new int[getAtkCount()];
		int n = 0;

		for (int i = 0; i < temp.length; i++) {
			MaskAtk atk = getAtkModel(i);

			if (atk != null && atk.getSet() == set)
				temp[n++] = i;
		}

		return Arrays.copyOf(temp, n);
	}

	/**
	 * get usable sets, which are sets with attacks, weight above 0 and an attack animation
	 * if there are none, the first set with attacks is used
	 */
	default int[] getAtkSets() {
		int count = getAtkSetCount();

		if (count <= 1)
			return new int[] { 0 };

		int anims = getPack().anim.getAtkAnimCount();
		int[] temp = new int[count];
		int n = 0;

		for (int i = 0; i < Math.min(count, anims); i++)
			if (getAtkSetWeight(i) > 0 && getAtkIndexes(i).length > 0)
				temp[n++] = i;

		if (n == 0) {
			for (int i = 0; i < count; i++)
				if (getAtkIndexes(i).length > 0)
					return new int[] { i };

			return new int[] { 0 };
		}

		return Arrays.copyOf(temp, n);
	}

	default int[] getAtkSetWeights() {
		int[] sets = getAtkSets();
		int[] ans = new int[sets.length];

		for (int i = 0; i < sets.length; i++)
			ans[i] = sets.length == 1 ? 1 : getAtkSetWeight(sets[i]);

		return ans;
	}

	int getAtkCount();

	int getAtkLoop();

	MaskAtk getAtkModel(int ind);

	MaskAtk[] getAtks();

	Identifier<Soul> getDeathAnim();

	List<Trait> getTraits(); // todo: deprecate this function, replace with Trait.getAllTraits

    List<Trait> getTraitsRaw();

	int getHb();

	int getHp();

	/**
	 * get the attack period
	 */
	int getItv();

	/**
	 * get the Enemy/Form this data represents
	 */
	Animable<AnimU<?>, UType> getPack();

	int getPost();

	Proc getProc();

	int getRange();

	MaskAtk getRepAtk();

	default AtkDataModel getResurrection() {
		return null;
	}

	default AtkDataModel getRevenge() {
		return null;
	}

	default AtkDataModel getCounter() {
		return null;
	}

	default AtkDataModel getGouge() {
		return null;
	}

	default AtkDataModel getResurface() {
		return null;
	}

	default AtkDataModel getRevive() {
		return null;
	}

	default AtkDataModel getGlass() {
		return null;
	}

	default AtkDataModel getAura() {
		return null;
	}

	int getSpeed();

	int getWill();

	/**
	 * get waiting time
	 */
	int getTBA();
	int getRealTBA();

	default int getTouch() {
		return Data.TCH_N;
	}

	int getWidth();

	boolean isLD();

	default boolean isLD(int ind) {
		return isLD();
	}

	boolean isOmni();

	default boolean isOmni(int ind) {
		return isOmni();
	}

	boolean isRange();

	int[][] rawAtkData();

	int touchBase();

	default Set<AbEnemy> getEnemySummon() {
		return new TreeSet<>();
	}

	default Set<Unit> getUnitSummon() {
		return new TreeSet<>();
	}

}
