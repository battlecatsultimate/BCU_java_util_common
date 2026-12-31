package common.battle.data;

import common.pack.Identifier;
import common.util.BattleStatic;
import common.util.Data;
import common.util.Data.Proc;
import common.util.stage.Music;

public interface MaskAtk extends BattleStatic {

	//options of getHit
	int HIT_ENEMY = 1;
	int HIT_ALLY = 2;
	int HIT_SELF = 4;
	int HIT_SOUND = 8;

	//who is hit by this attack and whether it plays sounds, as a combination of the HIT_ constants
	default int getHit() {
		return HIT_ENEMY | HIT_SOUND;
	}

	default int getAltAbi() {
		return 0;
	}

	int getAtk();

	default int getDire() {
		return 1;
	}

	/**
	 * set this attack belongs to. each attack set uses its own attack animation,
	 * set 0 uses the default attack animation and set 1 the first additional attack animation
	 */
	default int getSet() {
		return 0;
	}
	/**
	 * sound which is played when this attack hits something
	 * @return Sound that replaces the default hit sound, or {@code null} to use the default hit sound
	 */
	default Identifier<Music> getSound() {
		return null;
	}
	/**
	 * Whether this attack damages opponents, so it should be counted in the total damage
	 */
	default boolean hitsOpponents() {
		return (getHit() & HIT_ENEMY) != 0;
	}

	int getLongPoint();

	default int getMove() {
		return 0;
	}

	//move attack frames, 0 is default and instant
	default int getMoveTime() {
		return 0;
	}

	//move attack easing, -1 for ease out, 0 for no easing, 1 for ease in
	default int getMoveEase() {
		return 0;
	}

	boolean getSPtrait();

	Proc getProc();

	int getShortPoint();

	default int getTarget() {
		return Data.TCH_N;
	}

	boolean isOmni();

	boolean isRange();

	default int loopCount() {
		return -1;
	}

}
