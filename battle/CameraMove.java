package common.battle;

import common.battle.entity.Entity;
import common.util.BattleObj;

//a camera movement caused by an ability. Only holds the data, the platform moves the camera
public class CameraMove extends BattleObj {

	public static final int DEF_TIME = 150, DEF_SPEED = 10;
	//origin of the target position
	public static final int NO_PARENT = -1, ENEMY_BASE = 0, UNIT_BASE = 1, ATTACKER = 2, TARGET = 3;

	public final int parent;
	//entity to follow, null if the origin is a base
	public final Entity target;
	//offset from the origin in stage distance units, positive is right and down
	public final int x, y;
	//1 is zoomed out the most, 100 is zoomed in the most, 0 keeps the current zoom
	public final int zoom;
	//percentage of the remaining distance which the camera travels each frame
	public final int speed;
	public final int time;
	//player can't move the camera
	public final boolean lock;
	//camera goes back to where it was before
	public final boolean goBack;
	private int age = 0;

	public CameraMove(int parent, Entity target, int x, int y, int zoom, int speed, int time, boolean lock, boolean goBack) {
		this.parent = parent;
		this.target = target;
		this.x = x;
		this.y = y;
		this.zoom = Math.max(0, Math.min(100, zoom));
		this.speed = speed > 0 ? Math.min(100, speed) : DEF_SPEED;
		this.time = time > 0 ? time : DEF_TIME;
		this.lock = lock;
		this.goBack = goBack;
	}

	public void update() {
		if (!done())
			age++;
	}

	public boolean done() {
		return age >= time;
	}
}
