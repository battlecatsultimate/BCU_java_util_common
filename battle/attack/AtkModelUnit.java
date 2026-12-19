package common.battle.attack;

import common.CommonStatic;
import common.battle.BasisLU;
import common.battle.data.DataUnit;
import common.battle.data.MaskUnit;
import common.battle.data.PCoin;
import common.battle.entity.EEnemy;
import common.battle.entity.EUnit;
import common.battle.entity.EntCont;
import common.battle.entity.Entity;
import common.pack.Identifier;
import common.util.Data.Proc.SUMMON;
import common.util.stage.StageLimit;
import common.util.unit.AbEnemy;
import common.util.unit.EForm;
import common.util.unit.Form;
import common.util.unit.Level;
import common.util.unit.Unit;
import org.jcodec.common.tools.MathUtil;

public class AtkModelUnit extends AtkModelEntity {

	private final BasisLU bas;
	private final Proc[] buffed;

	protected AtkModelUnit(Entity ent, float d0, float d1, PCoin pcoin, Level lv) {
		super(ent, d0, d1, pcoin, lv);
		bas = ent.basis.b;
		buffed = new Proc[data.getAtkCount()];
		for (int i = 0; i < buffed.length; i++) {
			if(data.getAtkModel(i).getProc() == null)
				buffed[i] = Proc.blank();
			else
				buffed[i] = data.getAtkModel(i).getProc().clone();

			Unit u = ((MaskUnit) data).getPack().unit;
			if (!StageLimit.isComboBanned(e.basis.est.lim, C_STOP))
				buffed[i].STOP.time = (buffed[i].STOP.time * (100 + bas.getInc(C_STOP, u))) / 100;
			if (!StageLimit.isComboBanned(e.basis.est.lim, C_SLOW))
				buffed[i].SLOW.time = (buffed[i].SLOW.time * (100 + bas.getInc(C_SLOW, u))) / 100;
			if (!StageLimit.isComboBanned(e.basis.est.lim, C_WEAK))
				buffed[i].WEAK.time = (buffed[i].WEAK.time * (100 + bas.getInc(C_WEAK, u))) / 100;
			if (buffed[i].CRIT.prob > 0 && !StageLimit.isComboBanned(e.basis.est.lim, C_CRIT))
				buffed[i].CRIT.prob += bas.getInc(C_CRIT, u);
		}
	}

	@Override
	public void summon(SUMMON proc, Entity ent, Object acs, int resist) {
		if (proc.max_summon > 0 && e.getSummonCount() >= proc.max_summon)
			return;
		if (resist < 100) {
			if (proc.id == null || proc.id.cls == Unit.class) {
				Unit u = Identifier.getOr(proc.id, Unit.class);
				SUMMON.TYPE conf = proc.type;
				if (conf.same_health && ent.health <= 0)
					return;
				int time = proc.time;
				if (b.entityCount(-1) < b.maxNum - u.forms[Math.max(0, proc.form - 1)].du.getWill() || conf.ignore_limit) {
					int lvl = proc.mult + ((EUnit) e).lvl;
					if (conf.fix_buff)
						lvl = proc.mult;
					lvl = MathUtil.clip(lvl, 1, u.max + u.maxp);
					lvl *= (100.0 - resist) / 100;

					int dis = proc.dis == proc.max_dis ? proc.dis : (int) (proc.dis + b.r.nextFloat() * (proc.max_dis - proc.dis + 1));
					float up = ent.pos + getDire() * dis;
					int layer = e.spawnLayer;

					if (proc.type.layer_type == CommonStatic.LayerType.SET)
						layer = b.getValueBetween(proc.min_layer, proc.max_layer);
					else if (proc.type.layer_type == CommonStatic.LayerType.RELATIVE)
						layer += b.getValueBetween(proc.min_layer, proc.max_layer);

					Form summonForm = u.forms[Math.max(proc.form - 1, 0)];
					Level summonerLevel = ((EUnit) e).getLevel();
					EForm ef;

					//the summoned unit inherits the talents of the summoner
					if (summonerLevel != null && summonerLevel.getTalents().length > 0 && summonForm.du.getPCoin() != null)
						ef = new EForm(summonForm, new Level(proc.mult + ((EUnit) e).lvl, 0, Level.inheritTalents(summonForm.du.getPCoin(), summonerLevel.getTalents())));
					else
						ef = new EForm(summonForm, proc.mult + ((EUnit) e).lvl);
					EUnit eu = ef.invokeEntity(b, lvl, layer, layer);
					if (conf.same_health)
						eu.health = e.health;

					if (proc.tba == -1)
						eu.setWaitTime(eu.data.getTBA());
					else if (proc.tba > 0)
						eu.setWaitTime(proc.tba);

					eu.added(-1, (int) up);
					b.tempe.add(new EntCont(eu, time));
					e.addSummon(eu);
					eu.setSummon(conf.anim_type, conf.bond_hp ? e : null);
				}
			} else {
				AbEnemy ene = Identifier.getOr(proc.id, AbEnemy.class);
				SUMMON.TYPE conf = proc.type;
				if (conf.same_health && ent.health <= 0)
					return;

				int time = proc.time;
				int allow = b.st.data.allow(b, ene);
				if (allow >= 0 || conf.ignore_limit) {
					int dis = b.getValueBetween(proc.dis, proc.max_dis);
					float ep = ent.pos + getDire() * dis;
					float mula = proc.mult * 0.01f;
					float mult = proc.mult * 0.01f;

					mula *= (100.0f - resist) / 100;
					mult *= (100.0f - resist) / 100;

					int layer = e.spawnLayer;

					if (proc.type.layer_type == CommonStatic.LayerType.SET)
						layer = b.getValueBetween(proc.min_layer, proc.max_layer);
					else if (proc.type.layer_type == CommonStatic.LayerType.RELATIVE)
						layer += b.getValueBetween(proc.min_layer, proc.max_layer);

					EEnemy ee = ene.getEntity(b, acs, mult, mula, layer, layer, 0, -1);

					ee.group = allow;
					if (proc.tba == -1)
						ee.setWaitTime(ee.data.getTBA());
					else if (proc.tba > 0)
						ee.setWaitTime(proc.tba);

					if (ep < ee.data.getWidth())
						ep = ee.data.getWidth();

					if (ep > b.st.len - 800)
						ep = b.st.len - 800;

					ee.added(1, (int) ep);

					b.tempe.add(new EntCont(ee, time));
					e.addSummon(ee);

					if (conf.same_health)
						ee.health = e.health;

					ee.setSummon(conf.anim_type, conf.bond_hp ? e : null);
				}
			}
		} else
			ent.anim.getEff(INV);
	}

	@Override
	protected int getAttack(int ind, Proc proc) {
		int atk = atks[ind];
		if (abis[ind] == 1) {
			setProc(ind, proc);
			if (!StageLimit.isComboBanned(e.basis.est.lim, C_KB))
				proc.KB.dis = proc.KB.dis * (100 + bas.getInc(C_KB, ((MaskUnit) data).getPack().unit)) / 100;
		}
		if (e.data instanceof DataUnit)
			for (int j : BCShareable)
				proc.getArr(j).set(e.getProc().getArr(j));
		proc.getArr(P_BSTHUNT).set(e.getProc().getArr(P_BSTHUNT));
		if (((EUnit) e).legendGrade != -1)
			atk = atk * (100 + ORB_LEGEND_ATTACK[((EUnit) e).legendGrade]) / 100;

		extraAtk(ind);

		return atk;
	}

	@Override
	public Proc getProc(int ind) {
		if (e.status[P_SEAL][0] > 0 || ind >= buffed.length)
			return super.getProc(ind);
		return buffed[ind];
	}

}
