package common.battle.data;

import common.pack.Identifier;
import common.util.BattleStatic;
import common.util.Data;
import common.util.Data.Proc;
import common.util.stage.Music;

public interface MaskAtk extends BattleStatic {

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
	 * Whether this attack damages opponents, so it should be counted in the total damage. <br>
	 * dire 0 isn't an attack, -1 assists allies, 2 hits both allies and enemies, 3 only hits the attacker itself and 4 is a dummy which only plays a sound
	 */
	default boolean hitsOpponents() {
		return getDire() > 0 && getDire() < 3;
	}

	int getLongPoint();

	default int getMove() {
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
