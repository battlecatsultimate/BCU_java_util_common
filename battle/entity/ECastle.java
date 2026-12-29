package common.battle.entity;

import common.CommonStatic;
import common.battle.BasisLU;
import common.battle.StageBasis;
import common.battle.attack.AttackAb;
import common.battle.attack.AttackVolcano;
import common.util.anim.EAnimD;
import common.util.pack.EffAnim;
import common.util.pack.EffAnim.DefEff;
import common.util.stage.StageLimit;
import common.util.unit.Trait;

import java.util.Arrays;
import java.util.List;

public class ECastle extends AbEntity {

	private final StageBasis sb;
	public int hit = 0;

	public EAnimD<DefEff> smoke;
	public EAnimD<EffAnim.GuardEff> guard;
	public int smokeLayer = -1;
	public int smokeX = -1;
	public boolean isEnemy;

	public ECastle(StageBasis b) {
		super(b.st.trail ? Integer.MAX_VALUE
				: b.st.getCont().getCont().getSID().equals("000003") ? b.st.health * (b.est.star + 1) // might be bodged but EoC is the only sm with stars
				: b.st.health);
		sb = b;
		isEnemy = true;
	}

	public ECastle(StageBasis b, BasisLU lu) {
		super(lu.t().getBaseHealth(StageLimit.isComboBanned(b.est.lim, C_BASE), b));
		sb = b;
		isEnemy = false;
	}

	@Override
	public boolean damaged(AttackAb atk) {
		if (isEnemy && sb.activeGuard == 1) {
			if (guard != null)
				return false;
			EffAnim<EffAnim.GuardEff> eff = effas().A_E_GUARD;
			guard = eff.getEAnim(EffAnim.GuardEff.NONE);
			CommonStatic.setSE(SE_BARRIER_NON);
			return false;
		}
		boolean silent = atk.isSilent();

		if (!silent) {
			hit = 2;

			if(atk.isLongAtk || atk instanceof AttackVolcano)
				smoke = effas().A_WHITE_SMOKE.getEAnim(DefEff.DEF);
			else
				smoke = effas().A_ATK_SMOKE.getEAnim(DefEff.DEF);

			smokeLayer = (int) (atk.layer + 3 - sb.r.irDouble() * -6);
			smokeX = (int) (pos + 25 - sb.r.irDouble() * -25);
		}

		int ans = atk.atk;
		ans = (int) (ans * (1 + atk.getProc().ATKBASE.mult / 100.0));

		int satk = atk.getProc().SATK.mult;
		if (satk > 0) {
			ans *= (100 + satk) * 0.01;
			if (!silent) {
				sb.lea.add(new EAnimCont(pos, 9, effas().A_SATK.getEAnim(DefEff.DEF), -75f));
				sb.leaSort = true;
				CommonStatic.setSE(SE_SATK);
			}
		}
		if (atk.getProc().CRIT.mult > 0) {
			ans *= 0.01 * atk.getProc().CRIT.mult;
			if (!silent) {
				sb.lea.add(new EAnimCont(pos, 9, effas().A_CRIT.getEAnim(DefEff.DEF), -75f));
				sb.leaSort = true;
				CommonStatic.setSE(SE_CRIT);
			}
		}
		if (!silent && !atk.isMuted())
			CommonStatic.setSE(SE_HIT_BASE);
		health -= ans;

		if (health > maxH)
			health = maxH;

		if (health <= 0)
			health = 0;

		if(dire == -1 && CommonStatic.getConfig().shake && sb.shakeCoolDown[0] == 0 && (sb.shake == null || !Arrays.equals(sb.shake, SHAKE_MODE_BOSS))) {
			sb.shake = SHAKE_MODE_HIT;
			sb.shakeDuration = SHAKE_MODE_HIT[SHAKE_DURATION];
			sb.shakeCoolDown[0] = SHAKE_MODE_HIT[SHAKE_COOL_DOWN];
		}

		return true;
	}

	@Override
	public int getAbi() {
		return 0;
	}

	@Override
	public boolean isBase() {
		return true;
	}

	@Override
	public void postUpdate() {

	}

	@Override
	public boolean traitCompatible(List<Trait> t, Entity attacker, boolean targetOnly) {
		return true;
	}

	@Override
	public int touchable() {
		return TCH_N;
	}

	@Override
	public void update() {
		updateAnimation();

		if (hit > 0)
			hit--;
	}

	@Override
	public void updateAnimation() {
		//Do nothing
		if(smoke != null) {
			if(smoke.done()) {
				smoke = null;
				smokeLayer = -1;
				smokeX = -1;
			} else {
				smoke.update(false);
			}
		}
		if (guard != null) {
			if (guard.done())
				guard = null;
			else
				guard.update(false);
		}
	}

	@Override
	public void update2() {

	}

	public void guardBreak() {
		EffAnim<EffAnim.GuardEff> eff = effas().A_E_GUARD;
		guard = eff.getEAnim(EffAnim.GuardEff.BREAK);
		CommonStatic.setSE(SE_BARRIER_ABI);
	}
}
