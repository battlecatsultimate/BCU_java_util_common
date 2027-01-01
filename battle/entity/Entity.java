package common.battle.entity;

import common.CommonStatic;
import common.CommonStatic.BattleConst;
import common.battle.StageBasis;
import common.battle.attack.*;
import common.battle.data.*;
import common.pack.Identifier;
import common.pack.UserProfile;
import common.system.P;
import common.system.fake.FakeGraphics;
import common.system.fake.FakeTransform;
import common.util.BattleObj;
import common.util.Data;
import common.util.Data.Proc.POISON;
import common.util.Data.Proc.REVIVE;
import common.util.anim.AnimU;
import common.util.anim.AnimU.UType;
import common.util.anim.EAnimD;
import common.util.anim.EAnimI;
import common.util.anim.EAnimU;
import common.util.pack.EffAnim;
import common.util.pack.EffAnim.*;
import common.util.pack.Soul;
import common.util.stage.Music;
import common.util.stage.StageLimit;
import common.util.unit.Level;
import common.util.unit.Trait;

import java.util.*;

/**
 * Entity class for units and enemies
 */
@SuppressWarnings("ForLoopReplaceableByForEach")
public abstract class Entity extends AbEntity {
	public enum KillMode {
		NORMAL,
		SELF_DESTRUCT,
		SPIRIT
	}

	public static class AnimManager extends BattleObj {

		private final Entity e;
		private final int[][] status;

		/**
		 * dead FSM time <br>
		 * -1 means not dead<br>
		 * positive value means time remain for death anim to play
		 */
		public int dead = -1;

		/**
		 * KB anim, null means not being KBed, can have various value during battle
		 */
		private EAnimD<KBEff> back;

		/**
		 * entity anim
		 */
		private final EAnimU anim;

		/**
		 * corpse anim
		 */
		public EAnimD<ZombieEff> corpse;

		/**
		 * soul anim, null means not dead yet
		 */
		private EAnimI soul;

		/**
		 * smoke animation for each entity
		 */
		public EAnimD<DefEff> smoke;

		/**
		 * Layer for smoke animation
		 */
		public int smokeLayer;

		/**
		 * x-pos of smoke animation
		 */
		public int smokeX;

		/**
		 * responsive effect FSM time
		 */
		private int efft;

		/**
		 * responsive effect FSM type
		 */
		private byte eftp;

		/**
		 * on-entity effect icons<br>
		 * index defined by Data.A_()
		 */
		private final EAnimD<?>[] effs = new EAnimD[A_TOT];

		private AnimManager(Entity ent, EAnimU ea) {
			e = ent;
			anim = ea;
			status = e.status;
		}

		/**
		 * draw this entity
		 */
		public void draw(FakeGraphics gra, P p, float siz) {
			if (dead > 0 && soul != null) {
				//100 is guessed value comparing from BC
				p.y -= 100 * siz;
				soul.draw(gra, p, siz);
				return;
			}

			FakeTransform at = gra.getTransform();

			if (corpse != null) {
				corpse.paraTo(back);
				P corpseP = P.newP(p.x - 25f, p.y);
				corpse.draw(gra, corpseP, siz);
				P.delete(corpseP);
			}

			if (corpse == null || status[P_REVIVE][1] < REVIVE_SHOW_TIME) {
				if (corpse != null) {
					gra.setTransform(at);
					anim.changeAnim(UType.IDLE, false);
				}
			} else {
				gra.delete(at);
				return;
			}

			if(e.data instanceof CustomEntity) {
				if(e.kb.kbType == INT_HB && ((CustomEntity) e.data).kbBounce)
					anim.paraTo(back);
				else if(e.kb.kbType == INT_SW && ((CustomEntity) e.data).bossBounce)
					anim.paraTo(back);
				else if(e.kb.kbType != INT_HB && e.kb.kbType != INT_SW)
					anim.paraTo(back);
			} else {
				anim.paraTo(back);
			}

			if (dead == -1 && (e.kbTime <= 0 && e.kbTime != -1 || e.kb.kbType != INT_WARP))
				anim.draw(gra, p, siz);

			anim.paraTo(null);

			gra.setTransform(at);

			if (CommonStatic.getConfig().ref)
				e.drawAxis(gra, p, siz);

			gra.delete(at);
		}

		/**
		 * draw the effect icons
		 */
		public void drawEff(FakeGraphics g, P p, float siz) {
			if (dead != -1)
				return;
			if (status[P_WARP][2] != 0)
				return;

			FakeTransform at = g.getTransform();
			int EWID = 36;
			float x = p.x;
			if (effs[eftp] != null) {
				effs[eftp].draw(g, p, siz * 0.75f);
			}

			for(int i = 0; i < effs.length; i++) {
				if(i == A_B || i == A_E_B || i == A_DEMON_SHIELD || i == A_E_DEMON_SHIELD ||
						i == A_COUNTER || i == A_E_COUNTER || i == A_DMGCUT || i == A_E_DMGCUT ||
						i == A_DMGCAP || i == A_E_DMGCAP)
					continue;

				// i dont know why, but BCU drew certain effects twice. this is a bandaid fix.
				if (eftp != 0 && i == eftp)
					continue;

				if (((i == A_SLOW || i == A_E_SLOW) && status[P_STOP][0] != 0) || ((i == A_UP || i == A_E_UP) && status[P_WEAK][0] != 0) || ((i == A_CURSE || i == A_E_CURSE) && status[P_SEAL][0] != 0))
					continue;

				EAnimD<?> eae = effs[i];

				if (eae == null)
					continue;

				float offset = 0f;

				g.setTransform(at);
				eae.draw(g, new P(x, p.y+offset), siz * 0.75f);
				x -= EWID * e.dire * siz;
			}

			x = p.x;

			for(int i = 0; i < effs.length; i++) {
				if(i == A_B || i == A_E_B || i == A_DEMON_SHIELD || i == A_E_DEMON_SHIELD ||
						i == A_COUNTER || i == A_E_COUNTER || i == A_DMGCUT || i == A_E_DMGCUT ||
						i == A_DMGCAP || i == A_E_DMGCAP) {
					EAnimD<?> eae = effs[i];

					if(eae == null)
						continue;

					float offset = -25f * siz;

					g.setTransform(at);

					eae.draw(g, new P(x, p.y + offset), siz * 0.75f);
				}
			}

			g.delete(at);
		}

		/**
		 * get an effect icon
		 */
		@SuppressWarnings("unchecked")
		public void getEff(int t) {
			int dire = e.dire;
			if (t == INV) {
				if (eftp != 0)
					effs[eftp] = null;
				eftp = A_EFF_INV;
				effs[eftp] = effas().A_EFF_INV.getEAnim(DefEff.DEF);
				efft = effas().A_EFF_INV.len(DefEff.DEF);
			} else if (t == P_WAVE) {
				int id = dire == -1 ? A_WAVE_INVALID : A_E_WAVE_INVALID;
				EffAnim<DefEff> eff = dire == -1 ? effas().A_WAVE_INVALID : effas().A_E_WAVE_INVALID;
				effs[id] = eff.getEAnim(DefEff.DEF);
				status[P_WAVE][0] = eff.len(DefEff.DEF);
			} else if (t == STPWAVE) {
				effs[eftp] = null;
				eftp = dire == -1 ? A_WAVE_STOP : A_E_WAVE_STOP;
				EffAnim<DefEff> eff = dire == -1 ? effas().A_WAVE_STOP : effas().A_E_WAVE_STOP;
				effs[eftp] = eff.getEAnim(DefEff.DEF);
				efft = eff.len(DefEff.DEF);
			} else if (t == INVWARP) {
				effs[eftp] = null;
				eftp = dire == -1 ? A_FARATTACK : A_E_FARATTACK;
				EffAnim<DefEff> eff = dire == -1 ? effas().A_FARATTACK : effas().A_E_FARATTACK;
				effs[eftp] = eff.getEAnim(DefEff.DEF);
				efft = eff.len(DefEff.DEF);
			} else if (t == P_STOP) {
				int id = dire == -1 ? A_STOP : A_E_STOP;
				effs[id] = (dire == -1 ? effas().A_STOP : effas().A_E_STOP).getEAnim(DefEff.DEF);
			} else if (t == P_IMUATK) {
				effs[A_IMUATK] = effas().A_IMUATK.getEAnim(DefEff.DEF);
			} else if (t == P_SLOW) {
				int id = dire == -1 ? A_SLOW : A_E_SLOW;
				effs[id] = (dire == -1 ? effas().A_SLOW : effas().A_E_SLOW).getEAnim(DefEff.DEF);
			} else if (t == P_WEAK) {
				if (status[P_WEAK][1] <= 100) {
					int id = dire == -1 ? A_DOWN : A_E_DOWN;
					effs[id] = (dire == -1 ? effas().A_DOWN : effas().A_E_DOWN).getEAnim(DefEff.DEF);
				} else {
					int id = dire == -1 ? A_WEAK_UP : A_E_WEAK_UP;
					effs[id] = (dire == -1 ? effas().A_WEAK_UP : effas().A_E_WEAK_UP).getEAnim(WeakUpEff.UP);
				}
			} else if (t == P_CURSE) {
				int id = dire == -1 ? A_CURSE : A_E_CURSE;
				effs[id] = (dire == -1 ? effas().A_CURSE : effas().A_E_CURSE).getEAnim(DefEff.DEF);
			} else if (t == P_POISON) {
				int mask = status[P_POISON][0];
				EffAnim<?>[] arr = { effas().A_POI0, e.dire == -1 ? effas().A_POI1 : effas().A_POI1_E,
						effas().A_BLEED, effas().A_CORRODE, effas().A_POI4,
						effas().A_POI5, effas().A_POI6, effas().A_POI7 };
				for (int i = 0; i < A_POIS.length; i++)
					if ((mask & (1 << i)) > 0) {
						int id = A_POIS[i];
						effs[id] = ((EffAnim<DefEff>) arr[i]).getEAnim(DefEff.DEF);
					}

			} else if (t == P_SEAL) {
				effs[dire == -1 ? A_SEAL : A_E_SEAL] = (dire == -1 ? effas().A_SEAL : effas().A_E_SEAL).getEAnim(DefEff.DEF);
			} else if (t == P_STRONG) {
				int id = dire == -1 ? A_UP : A_E_UP;
				effs[id] = (dire == -1 ? effas().A_UP : effas().A_E_UP).getEAnim(DefEff.DEF);
			} else if (t == P_PAINT) {
				effs[A_PAINT] = effas().A_PAINT.getEAnim(DefEff.DEF);
			} else if (t == P_INTERFERENCE) {
				effs[A_INTERFERENCE] = effas().A_INTERFERENCE.getEAnim(DefEff.DEF);
			} else if (t == P_LETHAL) {
				int id = dire == -1 ? A_SHIELD : A_E_SHIELD;
				EffAnim<DefEff> ea = dire == -1 ? effas().A_SHIELD : effas().A_E_SHIELD;
				status[P_LETHAL][1] = ea.len(DefEff.DEF);
				effs[id] = ea.getEAnim(DefEff.DEF);
				CommonStatic.setSE(SE_LETHAL);
			} else if (t == P_WARP) {
				EffAnim<WarpEff> ea = effas().A_W;
				int ind = status[P_WARP][2];
				WarpEff pa = ind == 0 ? WarpEff.ENTER : WarpEff.EXIT;
				e.basis.lea.add(new WaprCont(e.pos, pa, e.currentLayer, anim, e.dire, (e.getAbi() & AB_TIMEI) != 0));
				e.basis.leaSort = true;
				CommonStatic.setSE(ind == 0 ? SE_WARP_ENTER : SE_WARP_EXIT);
				status[P_WARP][ind] = ea.len(pa);

			} else if (t == BREAK_ABI) {
				int id = dire == -1 ? A_B : A_E_B;
				effs[id] = (dire == -1 ? effas().A_B : effas().A_E_B).getEAnim(BarrierEff.BREAK);
				status[P_BREAK][0] = effs[id].len();
				CommonStatic.setSE(SE_BARRIER_ABI);
			} else if (t == BREAK_ATK) {
				int id = dire == -1 ? A_B : A_E_B;
				effs[id] = (dire == -1 ? effas().A_B : effas().A_E_B).getEAnim(BarrierEff.DESTR);
				status[P_BREAK][0] = effs[id].len();
				CommonStatic.setSE(SE_BARRIER_ATK);
			} else if (t == BREAK_NON) {
				int id = dire == -1 ? A_B : A_E_B;
				effs[id] = (dire == -1 ? effas().A_B : effas().A_E_B).getEAnim(BarrierEff.NONE);
				status[P_BREAK][0] = effs[id].len();
				CommonStatic.setSE(SE_BARRIER_NON);
			} else if (t == P_ARMOR) {
				int id = dire == -1 ? A_ARMOR : A_E_ARMOR;
				EffAnim<ArmorEff> eff = dire == -1 ? effas().A_ARMOR : effas().A_E_ARMOR;
				ArmorEff index = status[P_ARMOR][1] >= 0 ? ArmorEff.DEBUFF : ArmorEff.BUFF;
				effs[id] = eff.getEAnim(index);
			} else if (t == P_SPEED) {
				int id = dire == -1 ? A_SPEED : A_E_SPEED;
				EffAnim<SpeedEff> eff = dire == -1 ? effas().A_SPEED : effas().A_E_SPEED;
				SpeedEff index;

				if (status[P_SPEED][2] <= 1) {
					index = status[P_SPEED][1] >= 0 ? SpeedEff.UP : SpeedEff.DOWN;
				} else {
					int speed = e.data.getSpeed();
					index = status[P_SPEED][1] >= (speed > 0 && e.basis.getGlobalSpeed(-1, speed) > -1 ? e.basis.getGlobalSpeed(-1, speed) : speed)
							? SpeedEff.UP : SpeedEff.DOWN;
				}

				effs[id] = eff.getEAnim(index);
			} else if (t == P_LETHARGY) {
				int id = A_LETHARGY;
				EffAnim<LethEff> eff = effas().A_LETHARGY;
				LethEff index;

				if (status[P_LETHARGY][2] <= 1) {
					index = status[P_LETHARGY][1] >= 0 ? LethEff.DEBUFF : LethEff.BUFF;
				} else {
					int modifiedTba = e.applyLethargy(e.waitTime);
					index = status[P_LETHARGY][1] >= (modifiedTba > 0 && e.data.getTBA() > -1 ? e.data.getTBA() : modifiedTba)
							? LethEff.DEBUFF : LethEff.BUFF;
				}

				effs[id] = eff.getEAnim(index);
			} else if (t == P_SPEEDUP) {
				int id = dire == -1 ? A_SPEED : A_E_SPEED;
				EffAnim<SpeedEff> eff = dire == -1 ? effas().A_SPEED : effas().A_E_SPEED;
				SpeedEff index;

				index = status[P_SPEEDUP][0] > 0 ? SpeedEff.UP : SpeedEff.DOWN;

				effs[id] = eff.getEAnim(index);
			} else if (t == HEAL) {
				EffAnim<DefEff> eff = dire == -1 ? effas().A_HEAL : effas().A_E_HEAL;

				effs[dire == -1 ? A_HEAL : A_E_HEAL] = eff.getEAnim(DefEff.DEF);
			} else if (t == SHIELD_HIT) {
				int id = dire == -1 ? A_DEMON_SHIELD : A_E_DEMON_SHIELD;

				EffAnim<ShieldEff> eff = dire == -1 ? effas().A_DEMON_SHIELD : effas().A_E_DEMON_SHIELD;

				boolean half = e.currentShield * 1.0 / (e.getProc().DEMONSHIELD.hp * e.shieldMagnification) < 0.5;

				effs[id] = eff.getEAnim(half ? ShieldEff.HALF : ShieldEff.FULL);
				status[P_DEMONSHIELD][0] = effs[id].len();

				CommonStatic.setSE(SE_SHIELD_HIT);
			} else if (t == SHIELD_BROKEN) {
				int id = dire == -1 ? A_DEMON_SHIELD : A_E_DEMON_SHIELD;

				EffAnim<ShieldEff> eff = dire == -1 ? effas().A_DEMON_SHIELD : effas().A_E_DEMON_SHIELD;

				effs[id] = eff.getEAnim(ShieldEff.BROKEN);
				status[P_DEMONSHIELD][0] = effs[id].len();

				CommonStatic.setSE(SE_SHIELD_BROKEN);
			} else if (t == SHIELD_REGEN) {
				int id = dire == -1 ? A_DEMON_SHIELD : A_E_DEMON_SHIELD;

				EffAnim<ShieldEff> eff = dire == -1 ? effas().A_DEMON_SHIELD : effas().A_E_DEMON_SHIELD;

				effs[id] = eff.getEAnim(ShieldEff.REGENERATION);
				status[P_DEMONSHIELD][0] = effs[id].len();

				CommonStatic.setSE(SE_SHIELD_REGEN);
			} else if (t == SHIELD_BREAKER) {
				int id = dire == -1 ? A_DEMON_SHIELD : A_E_DEMON_SHIELD;

				EffAnim<ShieldEff> eff = dire == -1 ? effas().A_DEMON_SHIELD : effas().A_E_DEMON_SHIELD;

				effs[id] = eff.getEAnim(ShieldEff.BREAKER);
				status[P_DEMONSHIELD][0] = effs[id].len();

				CommonStatic.setSE(SE_SHIELD_BREAKER);
			} else if(t == P_COUNTER) {
				int id = dire == -1 ? A_COUNTER : A_E_COUNTER;

				EffAnim<DefEff> eff = dire == -1 ? effas().A_COUNTER : effas().A_E_COUNTER;

				effs[id] = eff.getEAnim(DefEff.DEF);
			} else if (t == P_DMGCUT) {
				int id = dire == -1 ? A_DMGCUT : A_E_DMGCUT;

				EffAnim<DefEff> eff = dire == -1 ? effas().A_DMGCUT : effas().A_E_DMGCUT;

				effs[id] = eff.getEAnim(DefEff.DEF);
			} else if (t == DMGCAP_FAIL) {
				int id = dire == -1 ? A_DMGCAP : A_E_DMGCAP;

				EffAnim<DmgCap> eff = dire == -1 ? effas().A_DMGCAP : effas().A_E_DMGCAP;

				effs[id] = eff.getEAnim(DmgCap.FAIL);
			} else if (t == DMGCAP_SUCCESS) {
				int id = dire == -1 ? A_DMGCAP : A_E_DMGCAP;

				EffAnim<DmgCap> eff = dire == -1 ? effas().A_DMGCAP : effas().A_E_DMGCAP;

				effs[id] = eff.getEAnim(DmgCap.SUCCESS);
			} else if (t == GUARD_HOLD) {
				int id = A_E_GREEN_GUARD;
				EffAnim<GuardEff> eff = effas().A_E_GUARD;
				effs[id] = eff.getEAnim(GuardEff.NONE);
				CommonStatic.setSE(SE_BARRIER_NON);
			} else if (t == GUARD_BREAK) {
				int id = A_E_GREEN_GUARD;
				EffAnim<GuardEff> eff = effas().A_E_GUARD;
				effs[id] = eff.getEAnim(GuardEff.BREAK);
				CommonStatic.setSE(SE_BARRIER_ABI);
			} else if (t == IMUATK_CD) {
				effs[A_IMUATK] = effas().A_IMUATKCD.getEAnim(DefEff.DEF);
			}
		}

		/**
		 * update effect icons animation
		 */
		private void checkEff() {
			int dire = e.dire;
			if (efft == 0)
				effs[eftp] = null;
			if (status[P_STOP][0] == 0) {
				byte id = dire == -1 ? A_STOP : A_E_STOP;
				effs[id] = null;
			}
			if (status[P_SLOW][0] == 0) {
				byte id = dire == -1 ? A_SLOW : A_E_SLOW;
				effs[id] = null;
			}
			if (status[P_WEAK][0] == 0) {
				byte id;

				if (status[P_WEAK][1] <= 100) {
					id = dire == -1 ? A_DOWN : A_E_DOWN;
				} else {
					id = dire == -1 ? A_WEAK_UP : A_E_WEAK_UP;
				}

				effs[id] = null;
			}
			if (status[P_CURSE][0] == 0) {
				byte id = dire == -1 ? A_CURSE : A_E_CURSE;
				effs[id] = null;
			}
			if (status[P_IMUATK][0] + status[P_IMUATK][1] + status[P_BSTHUNT][0] + status[P_BSTHUNT][1] == 0) {
				effs[A_IMUATK] = null;
			}
			if (status[P_POISON][0] == 0) {
				for(int i = 0; i < A_POIS.length; i++) {
					effs[A_POIS[i]] = null;
				}
			}
			if (status[P_SEAL][0] == 0) {
				effs[dire == -1 ? A_SEAL : A_E_SEAL] = null;
			}
			if (status[P_LETHAL][1] == 0) {
				byte id = dire == -1 ? A_SHIELD : A_E_SHIELD;
				effs[id] = null;
			} else
				status[P_LETHAL][1]--;
			if (status[P_WAVE][0] == 0) {
				byte id = dire == -1 ? A_WAVE_INVALID : A_E_WAVE_INVALID;
				effs[id] = null;
			} else
				status[P_WAVE][0]--;
			if (Arrays.stream(status[P_STRONG]).allMatch(v -> v == 0)) {
				byte id = dire == -1 ? A_UP : A_E_UP;
				effs[id] = null;
			}
			if (status[P_SPEEDUP][0] == 0 && status[P_SPEED][0] == 0) {
				byte id = dire == -1 ? A_SPEED : A_E_SPEED;
				effs[id] = null;
			}
			if (status[P_BREAK][0] == 0) {
				byte id = dire == -1 ? A_B : A_E_B;
				effs[id] = null;
			} else
				status[P_BREAK][0]--;

			if (status[P_ARMOR][0] == 0) {
				byte id = dire == -1 ? A_ARMOR : A_E_ARMOR;
				effs[id] = null;
			}

			if (status[P_LETHARGY][0] == 0) {
				byte id = A_LETHARGY;
				effs[id] = null;
			}

			if (status[P_INTERFERENCE][0] == 0)
				effs[A_INTERFERENCE] = null;

			if (status[P_PAINT][0] == 0)
				effs[A_PAINT] = null;

			byte healId = e.dire == -1 ? A_HEAL : A_E_HEAL;

			if(effs[healId] != null && effs[healId].done()) {
				effs[healId] = null;
			}

			if(effs[A_COUNTER] != null && effs[A_COUNTER].done()) {
				effs[A_COUNTER] = null;
			}

			if(effs[A_E_COUNTER] != null && effs[A_E_COUNTER].done()) {
				effs[A_E_COUNTER] = null;
			}

			if(effs[A_DMGCUT] != null && effs[A_DMGCUT].done()) {
				effs[A_E_DMGCUT] = null;
			}

			if(effs[A_E_DMGCUT] != null && effs[A_E_DMGCUT].done()) {
				effs[A_E_DMGCUT] = null;
			}

			if(effs[A_DMGCAP] != null && effs[A_DMGCAP].done()) {
				effs[A_DMGCAP] = null;
			}

			if(effs[A_E_DMGCAP] != null && effs[A_E_DMGCAP].done()) {
				effs[A_E_DMGCAP] = null;
			}

			efft--;
		}

		/**
		 * process kb animation <br>
		 * called when kb is applied
		 */
		private void kbAnim() {
			int t = e.kb.kbType;
			if (t != INT_SW && t != INT_WARP)
				if(e.status[P_REVIVE][1] >= REVIVE_SHOW_TIME) {
					e.anim.corpse = (e.dire == -1 ? effas().A_U_ZOMBIE : effas().A_ZOMBIE).getEAnim(ZombieEff.BACK);
				} else {
					if (e.anim.corpse != null) {
						if(e.anim.corpse.type == ZombieEff.REVIVE && e.data.getRevive() != null && e.data.getRevive().pre >= e.anim.corpse.len()) {
							e.basis.getAttack(e.aam.getAttack(e.data.getAtkCount() + 4));
						}

						e.anim.corpse = null;

						status[P_REVIVE][1] = 0;
					}

					setAnim(UType.HB, true);
				}
			else
				setAnim(UType.WALK, false);
			if (t == INT_WARP) {
				e.kbTime = status[P_WARP][0];
				getEff(P_WARP);
				status[P_WARP][2] = 1;
			}
			if (t == INT_KB)
				e.kbTime = status[P_KB][0];
			if (t == INT_HB)
				back = effas().A_KB.getEAnim(KBEff.KB);
			if (t == INT_SW)
				back = effas().A_KB.getEAnim(KBEff.SW);
			if (t == INT_ASS)
				back = effas().A_KB.getEAnim(KBEff.ASS);
			if (t != INT_WARP)
				e.kbTime += 1;
		}

		private int deathSurge = 0;

		/**
		 * set kill anim
		 */
		private void kill() {
			if (e.getProc().DEATHSURGE.perform(e.basis.r))
				deathSurge |= 1;
			else if (e.getProc().MINIDEATHSURGE.perform(e.basis.r))
				deathSurge |= 2;

			if (deathSurge != 0) {
				soul = UserProfile.getBCData().demonSouls.get(e.dire == -1 ? 1 : 0).getEAnim(UType.SOUL);
				dead = soul.len();
				CommonStatic.setSE(SE_DEATH_SURGE);
			} else {
				boolean isGlass = (e.getAbi() & AB_GLASS) != 0;

				if (isGlass && e.health > 0 && e.data.getGlass() != null)
					e.basis.getAttack(e.aam.getAttack(e.data.getAtkCount() + 5));

				Soul s = isGlass ? null : Identifier.get(e.data.getDeathAnim());
				dead = s != null ? (soul = s.getEAnim(UType.SOUL)).len() : 4;

				if (s != null && s.layertype != CommonStatic.LayerType.ORIG) {
					int slay = e.basis.getValueBetween(s.layer_0, s.layer_1);
					if (s.layertype == CommonStatic.LayerType.SET)
						e.currentLayer = slay;
					else if (s.layertype == CommonStatic.LayerType.RELATIVE)
						e.currentLayer += slay;
				}
			}
		}

		private int setAnim(UType t, boolean skip) {
			if (anim.type != t)
				anim.changeAnim(t, skip);
			return anim.len();
		}

		private void cont() {
			if (AnimU.isAtkType(anim.type))
				setAnim(UType.WALK, false);
			if (anim.type == UType.HB) {
				e.interrupt(0, 0f);
				setAnim(UType.WALK, false);
			}
		}

		private void update() {
			checkEff();

			for (int i = 0; i < effs.length; i++)
				if (effs[i] != null)
					effs[i].update(false);

			boolean checkKB = e.kb.kbType != INT_SW && e.kb.kbType != INT_WARP;
			if (status[P_STOP][0] == 0 && (e.kbTime <= 0 && e.kbTime != -1 || checkKB))
				anim.update(false);
			if (back != null)
				back.update(false);
			if (dead > 0) {
				if (soul != null)
					soul.update(false);
				dead--;
			}
			if (anim.done() && anim.type == UType.ENTER)
				setAnim(UType.IDLE, true);
			if (dead >= 0) {
				if (deathSurge > 0 && soul.len() - dead == 21) // 21 is guessed delay compared to BC
					e.aam.getDeathSurge(deathSurge);
				boolean selfDestructed = ((e.getAbi() & AB_GLASS) != 0) && e.health > 0;
				if (!selfDestructed && e.data.getResurrection() != null) {
					AtkDataModel adm = e.data.getResurrection();
					int startTime = soul == null ? 4 : soul.len();
					if ((adm.pre == startTime - dead) || (dead == 0 && adm.pre >= startTime && !e.dead))
						e.basis.getAttack(e.aam.getAttack(e.data.getAtkCount() + 1));
				}
			}
			if(smoke != null) {
				if(smoke.done()) {
					smoke = null;
					smokeLayer = -1;
					smokeX = -1;
				} else {
					smoke.update(false);
				}
			}

			e.dead = dead == 0;
		}

		private void updateAnimation() {
			for (int i = 0; i < effs.length; i++)
				if (effs[i] != null)
					effs[i].update(false);

			boolean checkKB = e.kb.kbType != INT_SW && e.kb.kbType != INT_WARP;

			if (status[P_STOP][0] == 0 && (e.kbTime <= 0 && e.kbTime != -1 || checkKB))
				anim.update(false);
			if (back != null)
				back.update(false);
			if (dead > 0 && soul != null)
				soul.update(false);
			if (corpse != null)
				corpse.update(false);

			if(smoke != null) {
				if(smoke.done()) {
					smoke = null;
					smokeLayer = -1;
					smokeX = -1;
				} else {
					smoke.update(false);
				}
			}
		}
	}

	protected static class AtkManager extends BattleObj {

		/**
		 * atk FSM time
		 */
		protected int atkTime;

		private int attacksLeft;

		/**
		 * atk id primarily for display
		 */
		private int tempAtk = -1;

		private final Entity e;

		//attack count of the attack set which is currently used
		private int multi;
		//attack sets which can be used, the weights are in the same order
		private final int[] sets;
		private final int[] setWeights;
		//attack set which is currently used
		private int curSet;
		//indexes of the attacks of the current attack set
		private int[] setAtks;
		//position inside of the attack sets
		private int seqPos = -1, seqLeft = 0;

		/**
		 * atk loop FSM type
		 */
		private int preID;

		//pre-atk time of the attack set which is currently used
		private int[] pres;

		/**
		 * atk loop FSM time
		 */
		private int preTime;

		private AtkManager(Entity ent) {
			e = ent;
			sets = e.data.getAtkSets();
			setWeights = e.data.getAtkSetWeights();
			loadSet(sets[0]);
			attacksLeft = e.data.getAtkLoop();
		}

		private void loadSet(int set) {
			int[][] raw = e.data.rawAtkData();
			curSet = set;
			setAtks = e.data.getAtkIndexes(set);
			pres = new int[multi = setAtks.length];
			for (int i = 0; i < multi; i++)
				pres[i] = raw[setAtks[i]][1];
		}

		//choose the attack set for the next attack, either random by weight or in order
		private void chooseSet() {
			if (sets.length == 1) {
				if (curSet != sets[0])
					loadSet(sets[0]);
				return;
			}

			int ind;

			if (e.data.isAtkSetSequence()) {
				if (seqLeft <= 0) {
					seqPos = (seqPos + 1) % sets.length;
					seqLeft = setWeights[seqPos];
				}
				seqLeft--;
				ind = seqPos;
			} else {
				int total = 0;
				for (int w : setWeights)
					total += w;

				int r = Math.min((int) (e.basis.r.nextFloat() * total), total - 1);
				ind = 0;
				while (r >= setWeights[ind]) {
					r -= setWeights[ind];
					ind++;
				}
			}

			if (curSet != sets[ind])
				loadSet(sets[ind]);
		}

		protected void startAttack() {
			chooseSet();
			atkTime = e.data.getAnimLen(curSet);
			preID = 0;
			preTime = pres[0];
			e.anim.setAnim(AnimU.getAtkType(curSet), true);
		}

		private void stopAtk() {
			if (atkTime > 0)
				atkTime = preTime = 0;
		}

		/**
		 * update attack state
		 */
		private void updateAttack() {
			atkTime--;
			if (preTime >= 0) {
				preTime--;
				if (preTime == 0) {
					int atk0 = preID;
					while (true) {
						if (++preID >= multi || pres[preID] != 0)
							break;
					}
					tempAtk = setAtks[(int) (atk0 + e.basis.r.nextFloat() * (preID - atk0))];
					e.basis.getAttack(e.aam.getAttack(tempAtk));
					if (preID < multi) {
						preTime = pres[preID];
					} else {
						attacksLeft--;
						e.waitTime = e.waitTBA = Math.max(e.applyLethargy(e.data.getTBA()), 0);
					}
				}
			}
			if (atkTime == 0) {
				e.skipSpawnBurrow = false;
				e.anim.setAnim(UType.IDLE, true);
			}
		}
	}

	private static class KBManager extends BattleObj {

		/**
		 * KB FSM type
		 */
		private int kbType;

		private final Entity e;

		/**
		 * remaining distance to KB
		 */
		private float kbDis;

		/**
		 * temp field to store wanted KB length
		 */
		private float tempKBdist;

		/**
		 * temp field to store wanted KB type
		 */
		private int tempKBtype = -1;

		private float initPos;
		private float kbDuration;
		private float time = 1;

		private KBManager(Entity ent) {
			e = ent;
		}

		/**
		 * process the interruption received
		 */
		private void doInterrupt() {
			int t = tempKBtype;
			if (t == -1)
				return;
			float d = tempKBdist;
			tempKBtype = -1;
			e.stopMove();
			e.walking = false;
			e.atkm.stopAtk();
			e.kbTime = KB_TIME[t];
			kbType = t;
			kbDis = d;
			initPos = e.pos;
			kbDuration = e.kbTime;
			time = 1;
			e.anim.kbAnim();
			e.anim.update();
		}

		private float easeOut(float time, float start, float end, float duration, float dire) {
			time /= duration;
			return -end * time * (time - 2) * dire + start;
		}

		private void interrupt(int t, float d) {
			if (t == INT_ASS && (e.getAbi() & AB_SNIPERI) > 0) {
				e.anim.getEff(INV);
				return;
			}
			if (t == INT_SW && (e.getAbi() & AB_IMUSW) > 0) {
				e.anim.getEff(INV);
				return;
			}
			int prev = tempKBtype;
			if (prev == -1 || KB_PRI[t] >= KB_PRI[prev]) {
				tempKBtype = t;
				tempKBdist = d;
			}
		}

		private void kbmove(float mov) {
			float lim = e.getLim();
			e.pos -= Math.min(mov, lim) * e.dire;
		}

		/**
		 * update KB state <br>
		 * in KB state: deal with warp, KB go back, and anim change <br>
		 * end of KB: check whether it's killed, deal with revive
		 */
		private void updateKB() {
			e.kbTime--;
			if (e.kbTime == 0) {
				if(e.isBase) {
					e.anim.setAnim(UType.HB, false);
					return;
				}

				if ((e.getAbi() & AB_GLASS) > 0 && e.atkm.atkTime - 1 == 0 && e.atkm.attacksLeft == 0) {
					e.kill(KillMode.SELF_DESTRUCT);

					return;
				}

				e.anim.back = null;

				if(e.status[P_REVIVE][1] > 0)
					e.anim.corpse = (e.dire == -1 ? effas().A_U_ZOMBIE : effas().A_ZOMBIE).getEAnim(ZombieEff.DOWN);

				e.anim.setAnim(UType.WALK, true);

				kbDuration = 0;
				initPos = 0;
				time = 1;

				if(kbType == INT_HB && e.health > 0 && e.getProc().DEMONSHIELD.hp > 0) {
					e.currentShield = (int) (e.getProc().DEMONSHIELD.hp * e.getProc().DEMONSHIELD.regen * e.shieldMagnification / 100.0);
					if (e.currentShield > e.maxCurrentShield)
						e.maxCurrentShield = e.currentShield;

					e.anim.getEff(SHIELD_REGEN);
				}

				if(kbType == INT_HB && e.data.getRevenge() != null && e.data.getRevenge().pre >= KB_TIME[INT_HB]) {
					e.basis.getAttack(e.aam.getAttack(e.data.getAtkCount()));
				}

				if (e.health <= 0)
					e.preKill();
			} else {
				if (kbType != INT_WARP && kbType != INT_KB) {
					float mov = kbDis / e.kbTime;
					kbDis -= mov;
					kbmove(mov);
				} else if (kbType == INT_KB) {
					if (time == 1) {
						kbDuration = e.kbTime;
					}

					float mov = easeOut(time, initPos, kbDis, kbDuration, -e.dire) - e.pos;
					mov *= -e.dire;

					kbmove(mov);

					time++;
				} else {
					e.anim.setAnim(UType.IDLE, false);
					if (e.status[P_WARP][0] > 0)
						e.status[P_WARP][0]--;
					if (e.status[P_WARP][1] > 0)
						e.status[P_WARP][1]--;
					EffAnim<WarpEff> ea = effas().A_W;
					if (e.kbTime + 1 == ea.len(WarpEff.EXIT)) {
						kbmove(kbDis);
						kbDis = 0;
						e.anim.getEff(P_WARP);
						e.status[P_WARP][2] = 0;
						e.kbTime -= 11;
					}
				}
				if (kbType == INT_HB && e.data.getRevenge() != null) {
					if (KB_TIME[INT_HB] - e.kbTime == e.data.getRevenge().pre)
						e.basis.getAttack(e.aam.getAttack(e.data.getAtkCount()));
				}
			}
		}
	}

	private static class PoisonToken extends BattleObj {

		private final Entity e;

		private final List<POISON> list = new ArrayList<>();

		//venom which were applied by an attacker with zombie killer
		private final Set<POISON> zkill = Collections.newSetFromMap(new IdentityHashMap<>());

		private PoisonToken(Entity ent) {
			e = ent;
		}

		private void add(POISON ws, boolean zk) {
			if (ws.type.unstackable)
				list.removeIf(e -> {
					boolean remove = e.type.unstackable && type(e) == type(ws);

					if (remove)
						zkill.remove(e);

					return remove;
				});
			ws.prob = 0; // used as counter
			list.add(ws);

			if (zk)
				zkill.add(ws);

			getMax();
		}

		private void clear() {
			list.clear();
			zkill.clear();
		}

		// marks the venom as zombie kill if attacker does the zombie kill
		private void checkZKill(POISON ws) {
			if (zkill.contains(ws) && e.zx.canZK())
				e.zx.tempZK = true;
		}

		private void damage(int dmg, int type) {
			type &= 3;
			long mul = type == 0 ? 100 : type == 1 ? e.maxH : type == 2 ? e.health : (e.maxH - e.health);
			e.damage += mul * dmg / 100;
		}

		private void getMax() {
			int max = 0;
			for (int i = 0; i < list.size(); i++)
				max |= 1 << type(list.get(i));
			e.status[P_POISON][0] = max;
		}

		private int type(POISON ws) {
			return ws.type.damage_type + (ws.damage < 0 ? 4 : 0);
		}

		private void update() {
			for (int i = 0; i < list.size(); i++) {
				POISON ws = list.get(i);
				if (ws.time > 0) {
					ws.time--;
					ws.prob--;// used as counter for itv
					if (e.health > 0 && ws.prob <= 0) {
						if (!ws.type.ignoreMetal && (e instanceof EEnemy && e.traits.contains(UserProfile.getBCData().traits.get(TRAIT_METAL)) || (e instanceof EUnit && (e.getAbi() & AB_METALIC) != 0))) {
							e.damage += 1;
							checkZKill(ws);
						} else {
							damage(ws.damage, type(ws));

							if (ws.damage > 0)
								checkZKill(ws);
						}
						ws.prob += ws.itv;
					}
				}
			}
			list.removeIf(w -> {
				if (w.time > 0)
					return false;

				zkill.remove(w);

				return true;
			});
			getMax();
		}

	}

	private static class WeakToken extends BattleObj {

		private final Entity e;

		private final List<int[]> list = new ArrayList<>();

		private WeakToken(Entity ent) {
			e = ent;
		}

		private void add(int[] is) {
			list.add(is);
			getMax();
		}

		private void getMax() {
			int max = 0;
			int val = list.isEmpty() ? 100 : list.get(0)[1];
			for (int i = 0; i < list.size(); i++) {
				int[] ws = list.get(i);
				max = Math.max(max, ws[0]);
				val = Math.min(val, ws[1]);
			}
			e.status[P_WEAK][0] = max;

			float ov = e.status[P_WEAK][1];

			e.status[P_WEAK][1] = val;

			if (ov > 100 && val <= 100) {
				if (e.dire == -1) {
					e.anim.effs[A_WEAK_UP] = null;
				} else {
					e.anim.effs[A_E_WEAK_UP] = null;
				}
			}
		}

		private void update() {
			for (int i = 0; i < list.size(); i++)
				list.get(i)[0]--;
			list.removeIf(w -> w[0] <= 0);
			getMax();
		}

	}

	private static class Barrier extends BattleObj {
		private final Entity e;
		private Barrier (Entity ent) { e = ent; }

		private void update() {
			if (e.status[P_BARRIER][0] > 0) {
				if (e.status[P_BARRIER][2] > 0) {
					e.status[P_BARRIER][2]--;
					if (e.status[P_BARRIER][2] == 0)
						breakBarrier(false);
				}
			} else if (e.status[P_BARRIER][1] > 0) {
				e.status[P_BARRIER][1]--;
				if (e.status[P_BARRIER][1] == 0) {
					e.status[P_BARRIER][0] = e.getProc().BARRIER.type.magnif ? (int) (e.shieldMagnification * e.getProc().BARRIER.health) : e.getProc().BARRIER.health;
					int timeout = e.getProc().BARRIER.timeout;
					if (timeout > 0)
						e.status[P_BARRIER][2] = timeout + effas().A_B.len(BarrierEff.NONE);
					e.anim.getEff(BREAK_NON);
				}
			}
		}

		private void breakBarrier(boolean abi) {
			e.status[P_BARRIER][0] = 0;

			int regen = e.getProc().BARRIER.regentime;
			if (regen > 0) {
				int len = abi ? effas().A_B.len(BarrierEff.BREAK) : effas().A_B.len(BarrierEff.DESTR);
				e.status[P_BARRIER][1] = regen + len;
			}

			e.anim.getEff(abi ? BREAK_ABI : BREAK_ATK);
		}
	}

	private static class ZombX extends BattleObj {

		private final Entity e;

		private final Set<Entity> list = new HashSet<>();

		/**
		 * temp field: marker for zombie killer
		 */
		private boolean tempZK;

		private int extraRev = 0;

		private ZombX(Entity ent) {
			e = ent;
		}

		private byte canRevive() {
			if (e.status[P_REVIVE][0] != 0)
				return 1;
			int tot = totExRev();
			if (tot == -1 || tot > extraRev)
				return 2;
			return 0;
		}

		private boolean canZK() {
			if (e.getProc().REVIVE.type.imu_zkill)
				return false;
			for (Entity zx : list)
				if (zx.getProc().REVIVE.type.imu_zkill)
					return false;
			return true;
		}

		private void damaged(AttackAb atk) {
			tempZK |= (atk.abi & AB_ZKILL) > 0 && canZK();
		}

		private void doRevive(int c) {
			int deadAnim = minRevTime();
			EffAnim<ZombieEff> ea = effas().A_ZOMBIE;
			deadAnim += ea.getEAnim(ZombieEff.REVIVE).len();
			e.status[P_REVIVE][1] = deadAnim;
			int maxR = maxRevHealth();
			e.health = e.maxH * maxR / 100;
			if (c == 1)
				e.status[P_REVIVE][0]--;
			else if (c == 2)
				extraRev++;
		}

		private int maxRevHealth() {
			int max = e.getProc().REVIVE.health;
			if (e.status[P_REVIVE][0] == 0)
				max = 0;
			for (Entity zx : list) {
				int val = zx.getProc().REVIVE.health;
				max = Math.max(max, val);
			}
			return max;
		}

		private int minRevTime() {
			int min = e.getProc().REVIVE.time;
			if (e.status[P_REVIVE][0] == 0)
				min = Integer.MAX_VALUE;
			for (Entity zx : list) {
				int val = zx.getProc().REVIVE.time;
				min = Math.min(min, val);
			}
			return min;
		}

		private void postUpdate() {
			if (e.health > 0)
				tempZK = false;
		}

		private boolean prekill() {
			int c = canRevive();
			if (!tempZK && c > 0) {
				int[][] status = e.status;
				doRevive(c);
				// clear state
				status[P_STOP] = new int[PROC_WIDTH];
				status[P_SLOW] = new int[PROC_WIDTH];
				status[P_WEAK] = new int[PROC_WIDTH];
				status[P_CURSE] = new int[PROC_WIDTH];
				status[P_SEAL] = new int[PROC_WIDTH];
				status[P_STRONG] = new int[PROC_WIDTH];
				status[P_INTERFERENCE] = new int[PROC_WIDTH];
				status[P_LETHAL] = new int[PROC_WIDTH];
				status[P_POISON] = new int[PROC_WIDTH];
				status[P_ARMOR] = new int[PROC_WIDTH];
				status[P_SPEED] = new int[PROC_WIDTH];
				status[P_LETHARGY] = new int[PROC_WIDTH];
				status[P_PAINT] = new int[PROC_WIDTH];
				e.traits = e.data.getTraits();
				return true;
			}
			return false;
		}

		private int totExRev() {
			int sum = 0;
			for (Entity zx : list) {
				int val = zx.getProc().REVIVE.count;
				if (val == -1)
					return -1;
				sum += val;
			}
			return sum;
		}

		/**
		 * update revive status
		 */
		private void updateRevive() {
			int[][] status = e.status;
			AnimManager anim = e.anim;

			list.removeIf(em -> {
				int conf = em.getProc().REVIVE.type.range_type;
				if (conf == 3)
					return false;
				if (conf == 2 || em.kbTime == -1)
					return em.kbTime == -1;
				return true;
			});
			List<AbEntity> lm = e.basis.inRange(TCH_ZOMBX, e.dire, 0, e.basis.st.len, false);
			for (int i = 0; i < lm.size(); i++) {
				if (lm.get(i) == e)
					continue;
				Entity em = ((Entity) lm.get(i));
				float d0 = em.pos + em.getProc().REVIVE.dis_0;
				float d1 = em.pos + em.getProc().REVIVE.dis_1;
				if ((d0 - e.pos) * (d1 - e.pos) > 0)
					continue;
				if (em.kb.kbType == INT_WARP)
					continue;
				REVIVE.TYPE conf = em.getProc().REVIVE.type;
				if (!conf.revive_non_zombie && e.traits.contains(UserProfile.getBCData().traits.get(TRAIT_ZOMBIE)))
					continue;
				int type = conf.range_type;
				if (type == 0 && (em.touchable() & (TCH_N | TCH_EX)) == 0)
					continue;
				list.add(em);
			}

			if (status[P_REVIVE][1] > 0) {
				EffAnim<ZombieEff> ea = e.dire == -1 ? effas().A_U_ZOMBIE : effas().A_ZOMBIE;
				if (anim.corpse == null) {
					anim.corpse = ea.getEAnim(ZombieEff.DOWN);
					anim.corpse.setTime(0);
				}
				if (status[P_REVIVE][1] == ea.getEAnim(ZombieEff.REVIVE).len() - 2) {
					anim.corpse = ea.getEAnim(ZombieEff.REVIVE);
					anim.corpse.setTime(0);
				}

				boolean isCorpseRevive = anim.corpse != null && anim.corpse.type == ZombieEff.REVIVE && e.data.getRevive() != null;

				if(e.kbTime == 0) {
					status[P_REVIVE][1]--;

					if (isCorpseRevive && anim.corpse.len() - status[P_REVIVE][1] - 2 == e.data.getRevive().pre)
						e.basis.getAttack(e.aam.getAttack(e.data.getAtkCount() + 4));
					if (anim.corpse != null)
						anim.corpse.update(false);
				}

				if (status[P_REVIVE][1] == 0) {
					if (isCorpseRevive && e.data.getRevive().pre >= e.anim.corpse.len())
						e.basis.getAttack(e.aam.getAttack(e.data.getAtkCount() + 4));

					anim.corpse = null;
				}
			}
		}

	}

	private static class SummonManager extends BattleObj {
		public List<Entity> children = new ArrayList<>();

		public void damaged(AttackAb atk, int dmg, boolean proc) {
			for (int i = 0; i < children.size(); i++) {
				if (proc)
					children.get(i).processProcs(atk);
				children.get(i).damage += dmg;
			}
		}
		public void update() {
			children.removeIf(e -> e.anim.dead == 0);
		}
	}

	public final AnimManager anim;

	protected final AtkManager atkm;

	private final ZombX zx = new ZombX(this);

	private final SummonManager bondTree = new SummonManager();

	/**
	 * game engine, contains environment configuration
	 */
	public final StageBasis basis;

	/**
	 * entity data, read only
	 */
	public final MaskEntity data;

	/**
	 * group, used for search
	 */
	public int group;

	/**
	 * Summoned entity without using summon ability<br>
	 * This is for calculating specific entity's actual damage output during the battle<br>
	 * This entity must not be removed from entity list in battle (Indicator of atk, hp, etc.)<br>
	 * if this list isn't empty
	 */
	public final List<ContAb> summoned = new ArrayList<>();

	//entities which were summoned by this entity using summon ability
	private final List<Entity> summons = new ArrayList<>();

	/**
	 * get number of summoned entities of this entity which are alive
	 * @return amount of entities that are summoned by this entity and still exist
	 */
	public int getSummonCount() {
		summons.removeIf(s -> s.dead);

		return summons.size();
	}

	/**
	 * registers an entity as summoned by this entity
	 * @param summon entity which has been summoned by this entity
	 */
	public void addSummon(Entity summon) {
		summons.add(summon);
	}

	/**
	 * Confirmation that this entity is fully dead, not being able to be revived, etc.<br>
	 * This variable is for counting entity number when summoned variable isn't empty
	 */
	public boolean dead = false;

	/**
	 * Damage given to targets<br>
	 * If entity has area attack and attacked several targets, then formula will be dmg * number_of_targets<br>
	 * Formula for calculating damage done to each target is min(atk, target_hp)
	 */
	public long damageGiven = 0;

	/**
	 * Damage taken from opponents
	 */
	public long damageTaken = 0;

	/**
	 * Total number of entities killed
	 */
	public int killCount = 0;

	/**
	 * Attacks it got hit by in the current frame.
	 * This gets instantly cleared upon post update.
	 */
	public Set<AttackAb> lastHitBy = new HashSet<>();

	/**
	 * Attacks it got hit by on the frame of KB into death.
	 */
	public Set<AttackAb> lastKilledBy = new HashSet<>();

	/**
	 * The time that this entity has been alive
	 */
	public int livingTime = 0;

	private final KBManager kb = new KBManager(this);

	/**
	 * layer of display, constant field
	 */
	public int currentLayer;

	/**
	 * layer when spawned in
	 */
	public int spawnLayer;

	/**
	 * proc status, contains ability-specific status data
	 */
	public final int[][] status = new int[PROC_TOT][PROC_WIDTH];

	/**
	 * trait of enemy, also target trait of unit, uses list
	 */
	public List<Trait> traits;

	/**
	 * traits while painted, only valid while the paint status lasts
	 */
	private List<Trait> paintedTraits;

	/**
	 * attack model
	 */
	protected final AtkModelEntity aam;

	/**
	 * temp field: damage accumulation
	 */
	private long damage;

	/**
	 * const field
	 */
	protected boolean isBase;

	/**
	 * KB/burrow state: <br>
	 * -1: dead (spirit) <br>
	 * positive: KB time count-down <br>
	 * negative: burrow type <br>
	 * 0: none of the above
	 */
	private int kbTime;

	/**
	 * wait FSM time (TBA)
	 */
	private int waitTime;
	/**
	 * full length of the current wait between attacks, -1 if waitTime isn't caused by an attack
	 */
	private int waitTBA = -1;

	/**
	 * remaining burrow distance
	 */
	private float bdist;

	/**
	 * poison proc processor
	 */
	private final PoisonToken pois = new PoisonToken(this);

	/**
	 * abilities that are activated after it's attacked
	 */
	private final List<AttackAb> tokens = new ArrayList<>();

	/**
	 * temp field within an update loop <br>
	 * used for moving determination
	 */
	private boolean touch;

	/**
	 * temp field: whether it can attack
	 */
	private boolean touchEnemy;

	/**
	 * weak proc processor
	 */
	private final WeakToken weaks = new WeakToken(this);

	private int altAbi = 0;

	private final Proc sealed = Proc.blank();

	/**
	 * determines whether to skip burrowing at spawn point
	 * burrow will happen after the first step or the first attack
	 * only used by boss
	 */
	protected boolean skipSpawnBurrow = false;

	/**
	 * temporary value for move check
	 */
	protected boolean moved = false;

	/**
	 * entity's barrier processor
	 */
	private final Barrier barrier = new Barrier(this);

	/**
	 * Entity's shield hp
	 */
	public int currentShield, maxCurrentShield;

	/**
	 * Used for regenerating shield considering enemy's magnification
	 */
	private final float shieldMagnification;

	/**
	 * Whether onLastBreathe is called or not
	 */
	private boolean killCounted = false;

	/**
	 * cooldown timer for regeneration ability
	 */
	private int regentimer;

	/**
	 * frames passed since the last aura attack
	 */
	private int auraTime;

	//timed attack movement, done once moveTick reaches moveTime
	private int moveDist, moveTime, moveTick, moveEase;

	public final Proc proc;

	protected Entity(StageBasis b, MaskEnemy de, EAnimU ea, float atkMagnif, float hpMagnif) {
		super((int) (de.getHp() * hpMagnif));
		basis = b;
		data = de;
		proc = data.getProc().clone();
		if (data.getRealTBA() < 0) {
			waitTime = data.getTBA();
		}
		aam = AtkModelEntity.getEnemyAtk(this, atkMagnif);
		anim = new AnimManager(this, ea);
		atkm = new AtkManager(this);
		presetStatus(hpMagnif);
		presetSealedProcs();
		maxCurrentShield = currentShield = (int) (de.getProc().DEMONSHIELD.hp * hpMagnif);
		shieldMagnification = hpMagnif;
		regentimer = getProc().HPREGEN.interval;
	}

	protected Entity(StageBasis b, MaskUnit de, EAnimU ea, float lvMagnif, float tAtk, float tHP, PCoin pc, Level lv) {
		super(
				(pc != null && lv != null && lv.getTalents().length == pc.max.length) ?
				(int) ((1 + (StageLimit.isComboBanned(b.est.lim, Data.C_DEF) ? 0 : b.b.getInc(Data.C_DEF, de.getPack().unit)) * 0.01) * (int) ((int) (Math.round(de.getHp() * lvMagnif) * tHP) * pc.getHPMultiplication(lv.getTalents()))) :
				(int) ((1 + (StageLimit.isComboBanned(b.est.lim, Data.C_DEF) ? 0 : b.b.getInc(Data.C_DEF, de.getPack().unit)) * 0.01) * (int) (Math.round(de.getHp() * lvMagnif) * tHP))
		);
		basis = b;
		data = de;
		proc = data.getProc().clone();
		if (data.getRealTBA() < 0) {
			waitTime = data.getTBA();
		}
		aam = AtkModelEntity.getUnitAtk(this, tAtk, lvMagnif, pc, lv);
		anim = new AnimManager(this, ea);
		atkm = new AtkManager(this);
		status[P_BARRIER][0] = getProc().BARRIER.type.magnif ? (int) (getProc().BARRIER.health * lvMagnif) : getProc().BARRIER.health;
		status[P_BARRIER][1] = getProc().BARRIER.regentime;
		status[P_BARRIER][2] = getProc().BARRIER.timeout;
		status[P_BURROW][0] = getProc().BURROW.count;
		status[P_REVIVE][0] = getProc().REVIVE.count;
		status[P_DMGCUT][0] = getProc().DMGCUT.type.magnif ? (int) (lvMagnif * getProc().DMGCUT.dmg) : getProc().DMGCUT.dmg;
		status[P_DMGCAP][0] = getProc().DMGCAP.type.magnif ? (int) (lvMagnif * getProc().DMGCAP.dmg) : getProc().DMGCAP.dmg;
		presetStatus(lvMagnif);
		presetSealedProcs();
		maxCurrentShield = currentShield = (int) (de.getProc().DEMONSHIELD.hp * lvMagnif);
		shieldMagnification = lvMagnif;
		regentimer = getProc().HPREGEN.interval;
	}

	private void presetStatus(float mag) {
		status[P_BARRIER][0] = getProc().BARRIER.type.magnif ? (int) (getProc().BARRIER.health * mag) : getProc().BARRIER.health;
		status[P_BARRIER][1] = getProc().BARRIER.regentime;
		status[P_BARRIER][2] = getProc().BARRIER.timeout;
		status[P_BURROW][0] = getProc().BURROW.count;
		status[P_REVIVE][0] = getProc().REVIVE.count;
		status[P_DMGCUT][0] = getProc().DMGCUT.type.magnif ? (int) (mag * getProc().DMGCUT.dmg) : getProc().DMGCUT.dmg;
		status[P_DMGCAP][0] = getProc().DMGCAP.type.magnif ? (int) (mag * getProc().DMGCAP.dmg) : getProc().DMGCAP.dmg;
		status[P_HPREGEN][2] = getProc().HPREGEN.scaleWithBuff ? (int) (mag * getProc().HPREGEN.amount) : getProc().HPREGEN.amount;
	}

	private void presetSealedProcs() {
		sealed.BURROW.set(data.getProc().BURROW);
		sealed.REVIVE.count = data.getProc().REVIVE.count;
		sealed.REVIVE.time = data.getProc().REVIVE.time;
		sealed.REVIVE.health = data.getProc().REVIVE.health;
		sealed.SPIRIT.id = data.getProc().SPIRIT.id;
	}

	public void altAbi(int alt) {
		altAbi ^= alt;

	}

	/**
	 * accept attack
	 */
	@Override
	public boolean damaged(AttackAb atk) {
		damageTaken += atk.atk;

		int dmg = getDamage(atk, atk.atk);
		boolean proc = true;

		if (getProc().HPREGEN.resetWhenDamaged && getProc().HPREGEN.prob > 0) {
			regentimer = getProc().HPREGEN.interval; // Reset if enabled
		}

		if (anim.corpse != null && anim.corpse.type == ZombieEff.REVIVE && status[P_REVIVE][1] >= REVIVE_SHOW_TIME)
			return false;

		Proc.CANNI imuCannon = getProc().IMUCANNON;
		if (atk.canon > 0 && imuCannon.exists() && (atk.canon & imuCannon.type) > 0) {
			if (imuCannon.mult != 100) {
				dmg = dmg * (100 - imuCannon.mult) / 100;
			} else {
				anim.getEff(P_WAVE);
				return false;
			}
		}

		// if immune to wave and the attack is wave, jump out
		if (atk.waveType != 5 && ((atk.waveType & WT_WAVE) > 0 || (atk.waveType & WT_MINI) > 0) && atk.canon != 16) {
			if (getProc().IMUWAVE.mult > 0)
				anim.getEff(P_WAVE);
			if (getProc().IMUWAVE.mult == 100)
				return false;
			else
				dmg = dmg * (100 - getProc().IMUWAVE.mult) / 100;
		}

		if ((atk.waveType & WT_MOVE) > 0) {
			if (getProc().IMUMOVING.mult > 0)
				anim.getEff(P_WAVE);
			if (getProc().IMUMOVING.mult == 100)
				return false;
			else
				dmg = dmg * (100 - getProc().IMUMOVING.mult) / 100;
		}

		if ((atk.waveType & (WT_VOLC | WT_MIVC)) > 0) {
			if (getProc().IMUVOLC.mult > 0)
				anim.getEff(P_WAVE);
			if (getProc().IMUVOLC.mult == 100)
				return false;
			else
				dmg = dmg * (100 - getProc().IMUVOLC.mult) / 100;
		}

		if ((atk.waveType & WT_BLST) > 0) {
			if (getProc().IMUBLAST.mult > 0)
				anim.getEff(P_WAVE);
			if (getProc().IMUBLAST.mult == 100)
				return false;
			else
				dmg = dmg * (100 - getProc().IMUBLAST.mult) / 100;
		}

		tokens.add(atk);

		Proc.PTC imuatk = getProc().IMUATK;
		if (imuatk.exists() && (atk.dire == -1 || receive(-1)) || traitCompatible(atk.trait, atk.attacker, false)) {
			if (status[P_IMUATK][0] + status[P_IMUATK][1] == 0 && imuatk.perform(basis.r)) {
				status[P_IMUATK][0] = (int) (imuatk.time * (1 + 0.2 / 3 * getFruit(atk.trait, atk.dire, -1)));
				status[P_IMUATK][1] = status[P_IMUATK][2] = imuatk.cd;
				anim.getEff(P_IMUATK);
			}
			if (status[P_IMUATK][0] > 0)
				return false;
		}
		if (getProc().IMUATKANY.exists()) { // todo: figure out if dodge orb is affected by treasure or by dodge ability
			if (status[P_IMUATK][0] == 0 && getProc().IMUATKANY.perform(basis.r)) {
				status[P_IMUATK][0] = 30;
				anim.getEff(P_IMUATK);
			}

			if (status[P_IMUATK][0] > 0)
				return false;
		}

		Proc.DMGCUT dmgcut = getProc().DMGCUT;

		if (dmgcut.exists() && ((dmgcut.type.traitIgnore && status[P_CURSE][0] == 0) || traitCompatible(atk.trait, atk.attacker, false))
				&& dmg < status[P_DMGCUT][0] && dmg > 0 && dmgcut.perform(basis.r)) {
			anim.getEff(P_DMGCUT);

			if (dmgcut.type.procs)
				proc = false;

			if (dmgcut.reduction == 100) {
				if (!proc)
					return false;
				dmg = 0;
			} else if (dmgcut.reduction != 0)
				dmg = dmg * (100 - dmgcut.reduction) / 100;
		}

		Proc.DMGCAP dmgcap = getProc().DMGCAP;

		if (dmgcap.exists() && ((dmgcap.type.traitIgnore && status[P_CURSE][0] == 0) || traitCompatible(atk.trait, atk.attacker, false)) && dmg > status[P_DMGCAP][0]
				&& dmgcap.perform(basis.r)) {
			anim.getEff(dmgcap.type.nullify ? DMGCAP_SUCCESS : DMGCAP_FAIL);
			if (dmgcap.type.procs)
				proc = false;

			if (dmgcap.type.nullify) {
				if (!proc)
					return false;
				dmg = 0;
			} else
				dmg = status[P_DMGCAP][0];
		}

		boolean barrierContinue = status[P_BARRIER][0] == 0;
		boolean shieldContinue = currentShield == 0;

		if (!barrierContinue) {
			if (atk.getProc().BREAK.prob > 0) {
				barrier.breakBarrier(true);
				barrierContinue = true;
			} else if (dmg >= status[P_BARRIER][0]) {
				barrier.breakBarrier(false);
				cancelAllProc();
			} else {
				anim.getEff(BREAK_NON);
				cancelAllProc();
			}
		}

		boolean metalKillerActivate = atk.getProc().METALKILL.mult > 0;

		if (dire == 1) {
			metalKillerActivate &= paintedOrOwnTraits().contains(UserProfile.getBCData().traits.get(TRAIT_METAL));
		} else if (dire == -1) {
			metalKillerActivate &= (data.getAbi() & AB_METALIC) != 0;
		}

		if (metalKillerActivate) {
			dmg = dmg + (int) Math.max(health * atk.getProc().METALKILL.mult / 100f, 1f);
		}

		if (!shieldContinue) {
			if (atk.getProc().SHIELDBREAK.prob > 0) {
				currentShield = 0;
				anim.getEff(SHIELD_BREAKER);
				shieldContinue = true;
			} else if (dmg >= currentShield) {
				currentShield = 0;
				anim.getEff(SHIELD_BROKEN);
			} else {
				currentShield -= dmg;

				if (currentShield > maxCurrentShield)
					currentShield = maxCurrentShield;

				anim.getEff(SHIELD_HIT);
			}
		}

		if (!barrierContinue)
			return false;

		boolean silent = atk.isSilent();

		//75.0 is guessed value compared from BC
		if (!silent && atk.getProc().CRIT.mult > 0) {
			basis.lea.add(new EAnimCont(pos, currentLayer, effas().A_CRIT.getEAnim(DefEff.DEF), -75f));
			basis.leaSort = true;

			CommonStatic.setSE(SE_CRIT);
		}

		//75.0 is guessed value compared from BC
		if (!silent && atk.getProc().SATK.mult > 0) {
			basis.lea.add(new EAnimCont(pos, currentLayer, effas().A_SATK.getEAnim(DefEff.DEF), -75f));
			basis.leaSort = true;

			CommonStatic.setSE(SE_SATK);
		}

		if (!silent && metalKillerActivate) {
			basis.lea.add(new EAnimCont(pos, currentLayer, (dire == 1 ? effas().A_E_METAL_KILLER : effas().A_METAL_KILLER).getEAnim(DefEff.DEF), -75f));
			basis.leaSort = true;
		}

		if (!shieldContinue)
			return false;

		if ((atk.waveType & (WT_VOLC | WT_MIVC)) > 0) {
			if ((getAbi() & AB_CSUR) > 0 && atk instanceof AttackVolcano) {
				AttackVolcano volc = (AttackVolcano) atk;

				if (volc.handler != null && !volc.handler.reflected && !volc.handler.surgeSummoned.contains(this)) {
					basis.lea.add(new SurgeSummoner(pos, currentLayer, (dire == 1 ? effas().A_E_COUNTERSURGE : effas().A_COUNTERSURGE).getEAnim(DefEff.DEF),
							this, volc.handler.time, atk.waveType, volc.handler.startPoint,
							volc.handler.endPoint, 100));
					basis.leaSort = true;
					volc.handler.surgeSummoned.add(this);
				}
			}
		}

		Identifier<Music> hitSound = atk.matk == null ? null : atk.matk.getSound();

		if (silent || atk.isMuted()) {
			// no hit sound
		} else if (hitSound != null) {
			if ((!isBase || basis.activeGuard != 1) && basis.sePlayed.add(hitSound.pack + ":" + hitSound.id))
				CommonStatic.setSE(hitSound);
		} else if (!isBase)
			CommonStatic.setSE((basis.r.irDouble() < 0.5 ? SE_HIT_0 : SE_HIT_1));
		else if (basis.activeGuard != 1)
			CommonStatic.setSE(SE_HIT_BASE);

		damage += dmg;
		zx.damaged(atk);

		if (this instanceof EEnemy)
			status[P_BOUNTY][0] = atk.getProc().BOUNTY.mult;

		if (atk.atk < 0)
			anim.getEff(HEAL);

		if (!silent) {
			//75.0 is guessed value compared from BC
			if (atk.isLongAtk || atk instanceof AttackVolcano)
				anim.smoke = effas().A_WHITE_SMOKE.getEAnim(DefEff.DEF);
			else
				anim.smoke = effas().A_ATK_SMOKE.getEAnim(DefEff.DEF);

			anim.smokeLayer = (int) (currentLayer + 3 - basis.r.nextFloat() * -6);
			anim.smokeX = (int) (pos + 25 - basis.r.nextFloat() * -50);
		}

		bondTree.damaged(atk, dmg, proc);

		final int FDmg = dmg;

		atk.notifyEntity(e -> {
			Proc.COUNTER counter = getProc().COUNTER;
			if (e.dire != dire && (e.touchable() & getTouch()) > 0 && counter.perform(basis.r)) {
				boolean isWave = (atk.waveType & WT_WAVE) > 0 || (atk.waveType & WT_MINI) > 0 || (atk.waveType & WT_MOVE) > 0 || (atk.waveType & WT_VOLC) > 0;
				if (!isWave || counter.type.counterWave != 0) {
					float[] ds = counter.minRange != 0 || counter.maxRange != 0 ? new float[]{pos + counter.minRange, pos + counter.maxRange} : aam.touchRange();
					int reflectAtk = FDmg;

					Proc reflectProc = Proc.blank();
					String[] par = { "CRIT", "KB", "WARP", "STOP", "SLOW", "WEAK", "POISON", "CURSE", "SNIPER", "VOLC", "MINIVOLC", "WAVE",
							"BOSS", "SEAL", "BREAK", "SUMMON", "SATK", "POIATK", "ARMOR", "SPEED", "LETHARGY", "SHIELDBREAK", "MINIWAVE",
							"DELAY" };

					if (counter.type.procType == 1 || counter.type.procType == 3)
						for (String s0 : par)
							if (s0.equals("VOLC") || s0.equals("WAVE") || s0.equals("MINIWAVE") || s0.equals("MINIVOLC")) {
								if (isWave && counter.type.counterWave == 2)
									reflectProc.get(s0).set(atk.getProc().get(s0));
							} else
								reflectProc.get(s0).set(atk.getProc().get(s0));

					if (data.getCounter() != null) {
						if (counter.type.useOwnDamage)
							reflectAtk = data.getCounter().atk;
						else
							reflectAtk = reflectAtk * counter.damage / 100;

						if (counter.type.procType >= 2) {
							Proc p = data.getCounter().getProc();
							for (String s0 : par)
								if (p.get(s0).perform(basis.r))
									reflectProc.get(s0).set(p.get(s0));
						}
					} else {
						if (counter.type.useOwnDamage)
							reflectAtk = getAtk();
						reflectAtk = reflectAtk * counter.damage / 100;

						if (counter.type.procType >= 2) {
							Proc p = data.getAllProc();
							for (String s0 : par) {
								if ((s0.equals("VOLC") || s0.equals("WAVE") || s0.equals("MINIWAVE")) && (!isWave || counter.type.counterWave != 2))
									continue;

								if (p.get(s0).perform(e.basis.r))
									reflectProc.get(s0).set(p.get(s0));
							}
						}
					}
					if (e.status[P_STRONG][0] != 0)
						reflectAtk += reflectAtk * e.status[P_STRONG][0] / 100;
					if (e.status[P_WEAK][0] > 0)
						reflectAtk = reflectAtk * e.status[P_WEAK][1] / 100;
					AttackSimple as = new AttackSimple(this, aam, reflectAtk, traits, getAbi(), reflectProc, ds[0], ds[1], e.data.getAtkModel(0), e.currentLayer, false);
					if (counter.type.areaAttack)
						as.capture();
					if (as.counterEntity(counter.type.outRange || (e.pos - ds[0]) * (e.pos - ds[1]) <= 0 ? e : null))
						anim.getEff(Data.P_COUNTER);
				}
			}

			int d = FDmg;

			if (status[P_ARMOR][0] > 0) {
				d = (int) (d * (100 + status[P_ARMOR][1]) / 100.0);
			}

			e.damageGiven += Math.min(d, health);

			if(e instanceof EUnit && ((EUnit) e).index != null) {
				int[] index = ((EUnit) e).index;

				basis.totalDamageGiven[index[0]][index[1]] += Math.min(d, health);
			}
		});

		if (proc)
			processProcs(atk);

		return true;
	}

	private int applyLethargy(int tba) {
		if (status[P_LETHARGY][0] > 0) {
			if (status[P_LETHARGY][2] == 0) {
				return tba + status[P_LETHARGY][1];
			} else if (status[P_LETHARGY][2] == 1) {
				return tba * (100 + status[P_LETHARGY][1]) / 100;
			} else if (status[P_LETHARGY][2] == 2) {
				return status[P_LETHARGY][1];
			}
		}
		return tba;
	}

	/**
	 * applies lethargy to a running TBA
	 */
	private void updateWaitTime() {
		if (waitTime <= 0 || waitTBA < 0)
			return;

		int total = Math.max(applyLethargy(data.getTBA()), 0);

		waitTime = Math.max(waitTime + total - waitTBA, 0);
		waitTBA = total;
	}

	public boolean processProcs(AttackAb atk) {
		// process proc part
		if (!(traitCompatible(atk.trait, atk.attacker, false) || (receive(-1) && atk.SPtr) || (receive(1) && !atk.SPtr))) {
			if (!atk.getProc().PAINT.type.consider)
				paint(atk);
			return false;
		}

		boolean cannonResist = atk.canon > 0 && getProc().IMUCANNON.exists() && (atk.canon & getProc().IMUCANNON.type) > 0;
		int dire = data instanceof MaskEnemy ? 1 : -1;
		int trait = atk.attacker instanceof MaskUnit ? atk.attacker.data.getTraitsRaw().size() : 1;
		Proc atkProc = atk.getProc();
		if (atkProc.POIATK.mult > 0) {
			int rst = getProc().IMUPOIATK.mult;

			if (rst == 100) {
				anim.getEff(INV);
			} else {
				float poiDmg = atkProc.POIATK.mult * (100 - rst) / 10000f;

				if (this.dire == -1 && basis.canon.deco == DECO_BASE_BARRIER)
					poiDmg *= basis.b.t().getDecorationMagnification(basis.canon.deco, Data.DECO_TOXIC);

				damage = (long) (damage + maxH * poiDmg);

				basis.lea.add(new EAnimCont(pos, currentLayer, effas().A_POISON.getEAnim(DefEff.DEF)));
				basis.leaSort = true;

				CommonStatic.setSE(SE_POISON);
			}
		}

		float f = getFruit(atk.trait, atk.dire, 1);
		float time = atk.origin instanceof AttackCanon ? 1 : 1 + f * 0.2f / 3;
		float dist = 1 + f * 0.1f;

		if (atkProc.STOP.time != 0 || atkProc.STOP.prob > 0) {
			int val = (int) (atkProc.STOP.time * time);
			float rst = getResistValue(atk, "IMUSTOP", getProc().IMUSTOP.mult);

			if (rst > 0f) {
				val = (int) (val * rst);

				if (val < 0)
					status[P_STOP][0] = Math.max(status[P_STOP][0], Math.abs(val));
				else
					status[P_STOP][0] = val;

				anim.getEff(P_STOP);
				basis.scoreActivated(SCORE_STOP, dire, trait);
			} else
				anim.getEff(INV);

			if(this.dire == -1 && basis.canon.deco == DECO_BASE_STOP) {
				status[P_STOP][0] = (int) (status[P_STOP][0] * basis.b.t().getDecorationMagnification(basis.canon.deco, Data.DECO_FREEZE));
			}
		}

		if (atkProc.SLOW.time != 0 || atkProc.SLOW.prob > 0) {
			int val = (int) (atkProc.SLOW.time * time);
			float rst = getResistValue(atk, "IMUSLOW", getProc().IMUSLOW.mult);

			if (rst > 0f) {
				val = (int) (val * rst);

				if (val < 0)
					status[P_SLOW][0] = Math.max(status[P_SLOW][0], Math.abs(val));
				else
					status[P_SLOW][0] = val;

				anim.getEff(P_SLOW);
				basis.scoreActivated(SCORE_SLOW, dire, trait);
			} else
				anim.getEff(INV);

			if(this.dire == -1 && basis.canon.deco == DECO_BASE_SLOW) {
				status[P_SLOW][0] = (int) (status[P_SLOW][0] * basis.b.t().getDecorationMagnification(basis.canon.deco, Data.DECO_SLOW));
			}
		}

		if (atkProc.WEAK.time > 0) {
			int val = (int) (atkProc.WEAK.time * time);
			float rst = getResistValue(
					atk,
					"IMUWEAK",
					Proc.checkSmartImu(atkProc.WEAK.mult - 100, getProc().IMUWEAK.smartImu, getProc().IMUWEAK.mult > 0) ? getProc().IMUWEAK.mult : 0
			);

			val = (int) (val * rst);
			if(this.dire == -1 && basis.canon.deco == DECO_BASE_GROUND) {
				val = (int) (val * basis.b.t().getDecorationMagnification(basis.canon.deco, Data.DECO_WEAK));
			}

			if (rst > 0f) {
				weaks.add(new int[] { val, atkProc.WEAK.mult });
				anim.getEff(P_WEAK);
				basis.scoreActivated(SCORE_WEAK, dire, trait);
			} else
				anim.getEff(INV);
		}

		if (atkProc.CURSE.time != 0 || atkProc.CURSE.prob > 0) {
			int val = (int) (atkProc.CURSE.time * time);
			float rst = getResistValue(atk, "IMUCURSE", getProc().IMUCURSE.mult);

			if (rst > 0f) {
				val = (int) (val * rst);
				if (val < 0)
					status[P_CURSE][0] = Math.max(status[P_CURSE][0], Math.abs(val));
				else
					status[P_CURSE][0] = val;

				anim.getEff(P_CURSE);
			} else
				anim.getEff(INV);

			if(this.dire == -1 && basis.canon.deco == DECO_BASE_CURSE) {
				status[P_CURSE][0] = (int) (status[P_CURSE][0] * basis.b.t().getDecorationMagnification(basis.canon.deco, Data.DECO_CURSE));
			}
		}

		if (atkProc.KB.dis != 0) {
			float rst = getResistValue(atk, "IMUKB", getProc().IMUKB.mult);

			if (rst > 0f) {
				status[P_KB][0] = atkProc.KB.time;

				interrupt(P_KB, atkProc.KB.dis * dist * rst);
				basis.scoreActivated(SCORE_KB, dire, trait);
			} else
				anim.getEff(INV);
		}

		if (atkProc.SNIPER.prob > 0)
			interrupt(INT_ASS, KB_DIS[INT_ASS]);

		if (atkProc.BOSS.prob > 0)
			interrupt(INT_SW, KB_DIS[INT_SW]);

		if (atkProc.WARP.exists())
			if (getProc().IMUWARP.mult < 100) {
				Proc.WARP warp = atkProc.WARP;

				interrupt(INT_WARP, warp.dis_0 + (int) (basis.r.nextFloat() * (warp.dis_1 - warp.dis_0)));

				EffAnim<WarpEff> e = effas().A_W;

				int len = e.len(WarpEff.ENTER) + e.len(WarpEff.EXIT);
				int val = (int) (warp.time * time);
				float rst = getResistValue(atk, "IMUWARP", getProc().IMUWARP.mult);
				val = (int) (val * rst);

				status[P_WARP][0] = val + len;
			} else
				anim.getEff(INVWARP);

		if (atkProc.SEAL.prob > 0) {
			int rst = data.getProc().IMUSEAL.mult;

			if (rst < 100) {
				int val = (int) (atkProc.SEAL.time * time);

				val = val * (100 - rst) / 100;

				if (val < 0)
					status[P_SEAL][0] = Math.max(status[P_SEAL][0], Math.abs(val));
				else
					status[P_SEAL][0] = val;

				anim.getEff(P_SEAL);
			} else
				anim.getEff(INV);
		}

		if (atkProc.POISON.time > 0) {
			int res = getProc().IMUPOI.covers(atkProc.POISON.type.damage_type) && Proc.checkSmartImu(atkProc.POISON.damage, getProc().IMUPOI.smartImu, getProc().IMUPOI.mult < 0) ? getProc().IMUPOI.mult : 0;

			if (res < 100) {
				POISON ws = (POISON) atkProc.POISON.clone();

				ws.time = ws.time * (100 - res) / 100;

				if (atk.atk != 0 && ws.type.modifAffected)
					ws.damage = (int) (ws.damage * (float) getDamage(atk, atk.atk) / atk.atk);

				// fixed damage can scale with the attack magnification of enemies or the level multiplier of units
				if (ws.type.lvScale && ws.type.damage_type == 0) {
					if (atk.attacker instanceof EEnemy)
						ws.damage = (int) (ws.damage * ((EEnemy) atk.attacker).mula);
					else if (atk.attacker instanceof EUnit)
						ws.damage = (int) (ws.damage * ((EUnit) atk.attacker).lvMult);
				}

				pois.add(ws, (atk.abi & AB_ZKILL) > 0);
				anim.getEff(P_POISON);
			} else
				anim.getEff(INV);
		}

		if (!isBase && atkProc.ARMOR.time > 0) {
			int res = Proc.checkSmartImu(atkProc.ARMOR.mult, getProc().IMUARMOR.smartImu, getProc().IMUARMOR.mult < 0) ? getProc().IMUARMOR.mult : 0;

			if (res < 100) {
				int val = (int) (atkProc.ARMOR.time * time);
				status[P_ARMOR][0] = val * (100 - res) / 100;
				status[P_ARMOR][1] = atkProc.ARMOR.mult;

				anim.getEff(P_ARMOR);
			} else
				anim.getEff(INV);
		}

		if (atkProc.SPEED.time > 0) {
			int res = getProc().IMUSPEED.mult;
			int speed = data.getSpeed();
			if (speed > 0 && basis.getGlobalSpeed(this.dire, speed) > 0)
				speed = basis.getGlobalSpeed(this.dire, speed);

			boolean b;

			if (atkProc.SPEED.type == 2)
				b = (speed > atkProc.SPEED.speed && res > 0) || (speed < atkProc.SPEED.speed && res < 0);
			else
				b = res < 0;
			// checkSmartImu returns true if smartImu is 0, but then buffs and debuffs are both affected, so res has to stay
			if (getProc().IMUSPEED.smartImu != 0 && Proc.checkSmartImu(atkProc.SPEED.speed, getProc().IMUSPEED.smartImu, b))
				res = 0;

			if (res < 100) {
				int val = (int) (atkProc.SPEED.time * time);
				status[P_SPEED][0] = val * (100 - res) / 100;
				status[P_SPEED][1] = atkProc.SPEED.speed;
				status[P_SPEED][2] = atkProc.SPEED.type;

				anim.getEff(P_SPEED);
			} else
				anim.getEff(INV);
		}

		if (atkProc.LETHARGY.time > 0) {
			int res = getProc().IMULETH.mult;
			int tba = data.getTBA();

			boolean isBuff; // Checking if the Lethargy TBA is < the getTBA TBA is how you determine if it's a buff or not for effs

			if (atkProc.LETHARGY.type == 2)
				isBuff = (tba > atkProc.LETHARGY.mult && res > 0) || (tba < atkProc.LETHARGY.mult && res < 0);
			else
				isBuff = res < 0;
			// checkSmartImu returns true if smartImu is 0, but then buffs and debuffs are both affected, so res has to stay
			if (getProc().IMULETH.smartImu != 0 && Proc.checkSmartImu(atkProc.LETHARGY.mult, getProc().IMULETH.smartImu, !isBuff))
				res = 0;

			if (res < 100) {
				int val = (int) (atkProc.LETHARGY.time * time);
				status[P_LETHARGY][0] = val * (100 - res) / 100;
				status[P_LETHARGY][1] = atkProc.LETHARGY.mult;
				status[P_LETHARGY][2] = atkProc.LETHARGY.type;
				if (atkProc.LETHARGY.timing.current)
					updateWaitTime();

				anim.getEff(P_LETHARGY); // This is the thing where it does the thing
			} else
				anim.getEff(INV);
		}
		// apply this last idiot
		paint(atk);
		return true;
	}

	//traits of the entity including paint, ignoring curse and seal
	protected List<Trait> paintedOrOwnTraits() {
		return status[P_PAINT][0] > 0 ? paintedTraits : data.getTraits();
	}

	//temporarily changes the traits of an enemy, or the target traits of a unit
	private void paint(AttackAb atk) {
		Proc.PAINT paint = atk.getProc().PAINT;

		if (!paint.exists() || paint.time <= 0)
			return;

		List<Trait> painted = paint.type.overwrite ? new ArrayList<>() : new ArrayList<>(data.getTraits());

		for (Identifier<Trait> id : paint.traits) {
			Trait trait = Identifier.get(id);

			if (trait != null && !painted.contains(trait))
				painted.add(trait);
		}

		paintedTraits = painted;
		status[P_PAINT][0] = paint.time;
		// cursed and sealed units stay without target traits
		if (this instanceof EEnemy || (status[P_CURSE][0] == 0 && status[P_SEAL][0] == 0))
			traits = painted;
		anim.getEff(P_PAINT);
	}

	public abstract float getResistValue(AttackAb atk, String procName, int procResist);

	/**
	 * get the current ability bitmask
	 */
	@Override
	public int getAbi() {
		if (status[P_SEAL][0] > 0)
			return (data.getAbi() ^ altAbi) & (AB_ONLY | AB_METALIC | AB_GLASS);
		return data.getAbi() ^ altAbi;
	}

	/**
	 * get the currently attack, only used in display and counter
	 */
	public int getAtk() {
		return aam.getAtk();
	}

	/**
	 * get the current proc array
	 */
	public Proc getProc() {
		if (status[P_SEAL][0] > 0)
			return sealed;
		return proc;
	}

	/**
	 * receive an interrupt
	 */
	public void interrupt(int t, float d) {
		if(isBase && health <= 0)
			return;

		kb.interrupt(t, d);
	}

	@Override
	public boolean isBase() {
		return isBase;
	}

	/**
	 * mark it dead, proceed death animation
	 *
	 * @param atk if this is true, it means it dies because of self-destruct,
	 * and entity will not drop money because of this
	 */
	public void kill(KillMode atk) {
		if (kbTime == -1)
			return;
		kbTime = -1;
		stopMove();
		atkm.stopAtk();
		anim.kill();
		basis.checkGuard();
		if (atk == KillMode.NORMAL)
			for (AttackAb attack : lastKilledBy)
				if (attack.attacker != null)
					attack.attacker.killCount++;
		weaks.list.clear();
		status[P_WEAK] = new int[PROC_WIDTH];
		status[P_STOP] = new int[PROC_WIDTH];
		status[P_SLOW] = new int[PROC_WIDTH];
	}

	/**
	 * This function stops enemy attack when continue is used
	 */
	public void cont() {
		stopMove();
		atkm.stopAtk();
		anim.cont();
	}

	/**
	 * update the entity after receiving attacks
	 */
	@Override
	public void postUpdate() {
		regenUpdate();

		int hb = data.getHb();
		long ext = health * hb % maxH;
		if (ext == 0)
			ext = maxH;
		if (status[P_ARMOR][0] > 0) {
			damage = (long) (damage * (100 + status[P_ARMOR][1]) / 100.0);
		}
		boolean wasAlive = health > 0;
		if (!isBase && damage > 0 && kbTime <= 0 && kbTime != -1 && (ext <= damage * hb || health < damage))
			interrupt(INT_HB, KB_DIS[INT_HB]);
		if (damage > 0 && isBase && basis.activeGuard == 1) {
			anim.getEff(GUARD_HOLD);
		} else {
			health -= damage;
		}

		if (health > maxH)
			health = maxH;
		damage = 0;

		// increase damage
		int strongThreshold = getProc().STRONG.health;
		if ((touchable() & TCH_CORPSE) == 0 && status[P_STRONG][0] == 0 && strongThreshold > 0 && health * 100 <= maxH * strongThreshold) {
			status[P_STRONG][0] = getProc().STRONG.mult;
			anim.getEff(P_STRONG);
		}
		// interference, improves chance and duration of procs
		int interferenceThreshold = getProc().INTERFERENCE.health;
		if ((touchable() & TCH_CORPSE) == 0 && status[P_INTERFERENCE][0] == 0 && interferenceThreshold > 0 && health * 100 <= maxH * interferenceThreshold) {
			status[P_INTERFERENCE][0] = 1;
			anim.getEff(P_INTERFERENCE);
		}
		// berserker increase damage
		int requiredKills = getProc().BERSERK.killCount;
		if ((touchable() & TCH_CORPSE) == 0 && status[P_STRONG][1] == 0 && requiredKills > 0 && killCount >= requiredKills) {
			status[P_STRONG][1] = getProc().BERSERK.mult;
			anim.getEff(P_STRONG);
		}
		// adrenaline
		int adrenalineThreshold = getProc().SPEEDUP.health;
		if (status[P_SPEEDUP][0] == 0 && (touchable() & TCH_CORPSE) == 0 && adrenalineThreshold > 0 && health * 100 <= maxH * adrenalineThreshold) {
			status[P_SPEEDUP][0] = getProc().SPEEDUP.mult;
			anim.getEff(P_SPEEDUP);
		}
		// lethal strike
		if (getProc().LETHAL.prob > 0 && health <= 0) {
			if (status[P_LETHAL][0] == 0 && getProc().LETHAL.perform(basis.r)) {
				health = 1;
				anim.getEff(P_LETHAL);
			}
			status[P_LETHAL][0]++;
		}

		// Z-kill icon, played when the damage taken here is the one that kills the zombie, regardless of how it got damaged
		if (wasAlive && health <= 0 && zx.tempZK && traits.contains(UserProfile.getBCData().traits.get(TRAIT_ZOMBIE))) {
			EAnimD<DefEff> eae = effas().A_Z_STRONG.getEAnim(DefEff.DEF);
			basis.lea.add(new EAnimCont(pos, currentLayer, eae));
			basis.leaSort = true;
			CommonStatic.setSE(SE_ZKILL);
		}

		for (int i = 0; i < tokens.size(); i++)
			tokens.get(i).model.invokeLater(tokens.get(i), this);
		tokens.clear();

		if(isBase && health <= 0)
			kbTime = 1;

		kb.doInterrupt();

		if ((getAbi() & AB_GLASS) > 0 && atkm.atkTime - 1 <= 0 && kbTime == 0 && atkm.attacksLeft == 0)
			kill(KillMode.SELF_DESTRUCT);

		// update ZKill
		zx.postUpdate();

		if (isBase && health < 0) {
			health = 0;
			atkm.stopAtk();
			anim.setAnim(UType.HB, true);
		}

		if(!dead || !summoned.isEmpty()) {
			livingTime++;
		}

		summoned.removeIf(s -> !s.activate);

		if (health <= 0 && zx.canRevive() == 0 && !killCounted) {
			onLastBreathe();
			killCounted = true;
			lastKilledBy.addAll(lastHitBy);
		}

		lastHitBy.clear();
	}

	/**
	 * Sets the animation that will be used for summon
	 * @param conf The type of animation used
	 */
	public void setSummon(int conf, Entity bond) {

		if (conf == 1) {
			kb.kbType = INT_WARP;
			kbTime = effas().A_W.len(WarpEff.EXIT);
			status[P_WARP][2] = 1;
		}

		if (conf == 2 && data.getPack().anim.anims.length >= 7) {
			kbTime = -3;
			bdist = -1;
		}

		if (conf == 3 && data.getPack().anim.anims.length >= 7) {
			status[P_BURROW] = new int[PROC_WIDTH];
			kbTime = -3;
			bdist = -1;
		}

		if (bond != null) {
			bond.bondTree.children.add(this);
			bondTree.children.add(bond);
		}
	}

	/**
	 * can be targeted by units that have traits in common with the entity they're attacking
	 * @param t The attack's trait list
	 * @param attacker The Entity attacking.
	 * @param targetOnly Used if this function is called as part of a "Target Only" call
	 */
	@Override
	public boolean traitCompatible(List<Trait> t, Entity attacker, boolean targetOnly) {
		if (targetOnly && isBase) return true;
		if (t.contains(null))
			return true;
		for (Trait trait : t)
			if (traits.contains(trait))
				return true;
		if (Trait.isTargetTraited(traits))
			for (int i = 0; i < t.size(); i++)
				if (t.get(i).targetType)
					return true;
		return false;
	}

	/**
	 * get touch mode bitmask
	 */
	@Override
	public int touchable() {
		int n = (getAbi() & AB_GHOST) > 0 ? TCH_EX : TCH_N;
		int ex = getProc().REVIVE.type.revive_others ? TCH_ZOMBX : 0;
		if (kbTime == -1 && anim.soul != null)
			return TCH_SOUL | ex;
		if (status[P_REVIVE][1] >= REVIVE_SHOW_TIME && anim.corpse != null && anim.corpse.type != ZombieEff.BACK)
			return TCH_CORPSE | ex;
		if (kbTime == -2 || kbTime == -4)
			return n | TCH_UG | ex;
		if (kbTime == -3)
			return TCH_UG | ex;
		if (anim.anim.type == UType.ENTER)
			return TCH_ENTER | ex;
		return (kbTime == 0 ? n : TCH_KB) | ex;
	}

	/**
	 * Remove existing proc to this entity
	 */
	private void cancelAllProc() {
		weaks.list.clear();
		pois.clear();

		for (int i = 0; i < REMOVABLE_PROC.length; i++)
			if (status[REMOVABLE_PROC[i]][0] > 0)
				status[REMOVABLE_PROC[i]][0] = 1;
	}

	private boolean walking = true;
	private boolean regenDisabled = false;

	private void regenerate() {
		int amount = status[P_HPREGEN][2];
		if (amount < 0 && !getProc().HPREGEN.noHB) { // I hope I did this right
			damage -= amount;
		} else {
			health += amount;
		}
		if (getProc().HPREGEN.removeProcs)
			cancelAllProc();
		if (health < 1) {
			regenDisabled = true;
			if (getProc().HPREGEN.noHB)
				preKill();
		}
	}

	private void regenUpdate() {
		if (getProc().HPREGEN.prob > 0 && !regenDisabled) {
			if (regentimer > 0) {
				if (((getProc().HPREGEN.idleTrigger && !walking && !dead) || !getProc().HPREGEN.idleTrigger) && ((getProc().HPREGEN.freezeEff && status[P_STOP][0] == 0) || !getProc().HPREGEN.freezeEff)) {
					regentimer--;
				}
				if (regentimer < 1) {
					if (getProc().HPREGEN.onlyOnce) {
						regenDisabled = true;
					}
					regentimer = getProc().HPREGEN.interval;
					if (basis.r.nextFloat() < (getProc().HPREGEN.prob / 100f)) {
						regenerate();
					}
				}
			}
		}
	}

	/**
	 * update the entity. order of update:
	 *  1st iteration (movement) :   TBA  -> procs time tick -> move (KB, burrow, standard) -> revive
	 *  2nd iteration (reactions):   validate walking OR go idle, start burrow, start attack -> update attack
	 */
	@Override
	public void update() {
		// decrement TBA
		if (waitTime > 0)
			waitTime--;

		updateProc();
		barrier.update();

		if (kbTime > 0)
			kb.updateKB();
		else if (status[P_STOP][0] == 0) {
			if (kbTime < -1)
				updateBurrow();
			else if (kbTime == 0 && walking && moveTick >= moveTime && !checkTouch())
				updateMove(0);
		}

		zx.updateRevive();
		updateAttackMove();
		updateAura();
	}

	//move attack
	public void startMove(int dist, int time, int ease) {
		stopMove();

		if (time <= 0) {
			pos += dist * dire;
			lastPosition = pos;
			return;
		}

		moveDist = dist;
		moveTime = time;
		moveEase = ease;
	}

	private void stopMove() {
		moveTime = 0;
		moveTick = 0;
	}

	private void updateAttackMove() {
		if (moveTick >= moveTime || status[P_STOP][0] != 0)
			return;

		// bases are updated during time stop as well
		if (isBase && basis.s_stop > 0 && (getAbi() & AB_TIMEI) == 0)
			return;

		float before = easeMove(moveTick / (float) moveTime);
		moveTick++;

		pos += (easeMove(moveTick / (float) moveTime) - before) * moveDist * dire;
		lastPosition = pos;
	}

	private float easeMove(float x) {
		if (moveEase > 0)
			return x * x;

		if (moveEase < 0)
			return x * (2 - x);

		return x;
	}

	//aura attack, pre atk is attack interval
	private void updateAura() {
		AtkDataModel aura = data.getAura();

		// kbTime below 0 means dead or burrowing
		if (aura == null || health <= 0 || kbTime < 0 || status[P_STOP][0] != 0 || status[P_REVIVE][1] != 0)
			return;

		if (anim.anim.type == UType.ENTER || (kbTime > 0 && kb.kbType == INT_WARP))
			return;

		// bases are updated during time stop as well
		if (isBase && basis.s_stop > 0 && (getAbi() & AB_TIMEI) == 0)
			return;

		if (++auraTime >= Math.max(1, aura.pre)) {
			auraTime = 0;
			basis.getAttack(aam.getAttack(data.getAtkCount() + 7));
		}
	}

	@Override
	public void update2() {
		// short-circuit non-reacting exceptions
		if (kbTime != 0 || (isBase && health <= 0) || anim.anim.type == UType.ENTER || status[P_REVIVE][1] != 0) {
			anim.update();
			bondTree.update();
			return;
		}

		// being frozen doesn't invalidate neither reactions nor walking readiness:
		// entities still change animation while frozen based on collisions
		// entities move in the same frame freeze proc ends
		boolean nstop = status[P_STOP][0] == 0;

		// if not attacking check collisions, act accordingly
		if(atkm.atkTime == 0) {
			if (checkTouch()) {
				walking = false;
				anim.setAnim(UType.IDLE, true);
				if(nstop) {
					if (status[P_BURROW][0] != 0 && !skipSpawnBurrow && (basis.getBase(dire).pos - pos) * dire > data.touchBase())
						startBurrow();
					else if (waitTime == 0 && touchEnemy && atkm.attacksLeft != 0)
						atkm.startAttack();
				}
			} else {
				walking = true;
				anim.setAnim(UType.WALK, true);
			}
		}

		if (atkm.atkTime > 0 && nstop)
			atkm.updateAttack();

		anim.update();
		bondTree.update();
	}

	@Override
	public void updateAnimation() {
		//update animation
		anim.updateAnimation();
	}

	protected int critCalc(boolean isMetal, int ans, AttackAb atk) {
		int satk = atk.getProc().SATK.mult;
		if (satk > 0)
			ans = (int) (ans * (100 + satk) * 0.01);
		int crit = atk.getProc().CRIT.mult;
		int criti = getProc().CRITI.mult;
		if (criti == 100)
			crit = 0;
		else if (criti != 0)
			crit = (int) (crit * (100 - getProc().CRITI.mult) / 100.0);
		if (isMetal)
			if (crit > 0)
				ans = (int) (ans * 0.01 * crit);
			else if (crit < 0)
				ans = (int) Math.max(1, health * crit / -100);
			else
				ans = ans > 0 ? 1 : 0;
		else if (crit > 0)
			ans = (int) (ans * 0.01 * crit);
		else if (crit < 0)
			ans = (int) Math.max(1, health / 1000);
		return ans;
	}

	/**
	 * determine the amount of damage received from this attack
	 */
	protected abstract int getDamage(AttackAb atk, int ans);

	/**
	 * called when entity starts final hb, no revive, no lethal strike
	 */
	protected abstract void onLastBreathe();

	/**
	 * get max distance to go back
	 */
	protected abstract float getLim();

	protected abstract int traitType();

	/**
	 * move forward <br>
	 * extmov: speedup combo extra distance
	 */
	protected void updateMove(float extmov) {
		if (moved)
			skipSpawnBurrow = false;
		moved = true;

		if(status[P_SLOW][0] > 0) {

			pos += 0.25f * dire;

		} else {
			int speed = data.getSpeed();
			if (speed > 0 && basis.getGlobalSpeed(dire, speed) > -1)
				speed = basis.getGlobalSpeed(dire, speed);
			float mov = speed * 0.5f;

			if (status[P_SPEED][0] > 0) {
				if (status[P_SPEED][2] == 0) {
					mov += status[P_SPEED][1] * 0.5f;
				} else if (status[P_SPEED][2] == 1) {
					mov = mov * (100 + status[P_SPEED][1]) / 100;
				} else if (status[P_SPEED][2] == 2) {
					mov = status[P_SPEED][1] * 0.5f;
				}
			}

			if (status[P_SPEEDUP][0] != 0) {
				mov += (mov * status[P_SPEEDUP][0] / 100f);
				mov = (float) Math.round(mov * 4f) / 4f;
			}

			pos += (mov + extmov) * dire;

		}

		if (kbTime == 0)
			lastPosition = pos;

	}

	private void drawAxis(FakeGraphics gra, P p, float siz) {
		// after this is the drawing of hit boxes
		siz *= 1.25f;
		float rat = BattleConst.ratio;
		float poa = p.x - pos * rat * siz;
		int py = (int) p.y;
		int h = (int) (640 * rat * siz);
		gra.setColor(FakeGraphics.RED);
		for (int i = 0; i < data.getAtkCount(); i++) {
			float[] ds = aam.inRange(i);
			float d0 = Math.min(ds[0], ds[1]);
			float ra = Math.abs(ds[0] - ds[1]);
			int x = (int) (d0 * rat * siz + poa);
			int y = (int) (p.y + 100 * i * rat * siz);
			int w = (int) (ra * rat * siz);
			if (atkm.tempAtk == i)
				gra.fillRect(x, y, w, h);
			else
				gra.drawRect(x, y, w, h);
		}
		gra.setColor(FakeGraphics.YELLOW);
		int x = (int) ((pos + data.getRange() * dire) * rat * siz + poa);
		gra.drawLine(x, py, x, py + h);
		gra.setColor(FakeGraphics.BLUE);
		int bx = (int) ((dire == -1 ? pos : pos - data.getWidth()) * rat * siz + poa);
		int bw = (int) (data.getWidth() * rat * siz);
		gra.drawRect(bx, (int) p.y, bw, h);
		gra.setColor(FakeGraphics.CYAN);
		gra.drawLine((int) (pos * rat * siz + poa), py, (int) (pos * rat * siz + poa), py + h);
		atkm.tempAtk = -1;
	}

	/**
	 * get the extra proc time due to fruits, for EEnemy only
	 */
	private float getFruit(List<Trait> trait, int dire, int e) {
		if (!receive(dire) || receive(e))
			return 0;
		ArrayList<Trait> sharedTraits = new ArrayList<>(trait);
		sharedTraits.retainAll(traits);
		return basis.b.t().getFruit(sharedTraits);
	}

	/**
	 * called when last KB reached
	 */
	private void preKill() {
		Soul s = Identifier.get(data.getDeathAnim());
		if (s != null && s.audio != null)
			CommonStatic.setSE(s.audio);
		else
			CommonStatic.setSE(basis.r.irDouble() < 0.5 ? SE_DEATH_0 : SE_DEATH_1);

		if (zx.prekill())
			return;

		kill(KillMode.NORMAL);
	}

	/**
	 * determines atk direction for procs and abilities
	 */
	private boolean receive(int dire) {
		return traitType() != dire;
	}

	private void startBurrow() {
		stopMove();
		status[P_BURROW][0]--;
		status[P_BURROW][2] = anim.setAnim(UType.BURROW_DOWN, false);
		kbTime = -2;
	}

	private void updateBurrow() {
		if (kbTime == -2) {
			// burrow down
			status[P_BURROW][2]--;
			if (data.getGouge() != null && anim.anim.len() - status[P_BURROW][2] == data.getGouge().pre)
				basis.getAttack(aam.getAttack(data.getAtkCount() + 2));
			if (status[P_BURROW][2] == 0) {
				bdist = data.getRepAtk().getProc().BURROW.dis;
				anim.setAnim(UType.BURROW_MOVE, true);
				kbTime = -3;
			}
		}
		if (kbTime == -3) {
			// move underground
			float oripos = pos;
			if (bdist < 0) {
				status[P_BURROW][2] = anim.setAnim(UType.BURROW_UP, false) + 1;
				kbTime = -4;
			} else if ((basis.getBase(dire).pos - pos) * dire - data.touchBase() <= 0) {
				status[P_BURROW][2] = anim.setAnim(UType.BURROW_UP, true);
				kbTime = -4;
			} else {
				updateMove(0);
				bdist -= (pos - oripos) * dire;
			}
		}
		if (kbTime == -4) {
			// burrow up
			status[P_BURROW][2]--;
			if (data.getResurface() != null && anim.anim.len() - status[P_BURROW][2] == data.getResurface().pre)
				basis.getAttack(aam.getAttack(data.getAtkCount() + 3));
			if (status[P_BURROW][2] == 0)
				kbTime = 0;
		}

	}

	/**
	 * update proc status
	 */
	private void updateProc() {
		if (status[P_STOP][0] > 0)
			status[P_STOP][0]--;
		if (status[P_SLOW][0] > 0)
			status[P_SLOW][0]--;
		if (status[P_CURSE][0] > 0)
			status[P_CURSE][0]--;
		if (status[P_SEAL][0] > 0)
			status[P_SEAL][0]--;
		if (status[P_IMUATK][0] > 0)
			status[P_IMUATK][0]--;
		else if (status[P_IMUATK][1] > 0) {
			if (status[P_IMUATK][1] == status[P_IMUATK][2]) {
				anim.getEff(IMUATK_CD);
			}
			status[P_IMUATK][1]--;
		}
		if (status[P_ARMOR][0] > 0)
			status[P_ARMOR][0]--;
		if (status[P_SPEED][0] > 0)
			status[P_SPEED][0]--;
		if (status[P_LETHARGY][0] > 0)
			status[P_LETHARGY][0]--;
		if (status[P_PAINT][0] > 0 && --status[P_PAINT][0] == 0)
			traits = data.getTraits();
		if (status[P_BSTHUNT][0] > 0)
			status[P_BSTHUNT][0]--;
		else if (status[P_BSTHUNT][1] > 0) {
			if (status[P_BSTHUNT][1] == status[P_BSTHUNT][2]) {
				anim.getEff(IMUATK_CD);
			}
			status[P_BSTHUNT][1]--;
		}
		// update tokens
		weaks.update();
		pois.update();
	}

	/**
	 * get touch state
	 */
	public int getTouch() {
		if ((getAbi() & AB_CKILL) > 0)
			return data.getTouch() | TCH_CORPSE;
		return data.getTouch();
	}

	/**
	 * verify touch state
	 */
	public boolean checkTouch() {
		touch = true;
		float[] ds = aam.touchRange();
		List<AbEntity> le = basis.inRange(getTouch(), -dire, ds[0], ds[1], false);
		boolean blds;
		if (data.isLD() || data.isOmni()) {
			float bpos = basis.getBase(dire).pos;
			blds = (bpos - pos) * dire > data.touchBase();
			if (blds)
				le.remove(basis.getBase(dire));
			if (dire == -1 && pos <= bpos && !le.contains(basis.getBase(dire)))
				le.add(basis.getBase(dire));
			else if(dire == 1 && pos >= bpos && !le.contains(basis.getBase(dire)))
				le.add(basis.getBase(dire));
			blds &= le.isEmpty();
		} else {
			blds = le.isEmpty();
		}
		if (blds)
			touch = false;
		touchEnemy = touch;
		if ((getAbi() & AB_ONLY) > 0) {
			touchEnemy = false;
			for (int i = 0; i < le.size(); i++)
				if (le.get(i).traitCompatible(traits, this, true))
					touchEnemy = true;
		}
		return touch;
	}

	public void setWaitTime(int t) {
		waitTime = t;
		waitTBA = -1;
	}
}
