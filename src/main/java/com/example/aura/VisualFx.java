package com.example.aura;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/**
 * Client-side particle visuals: wings behind the back and shooting stars.
 * (Sky, moon, stars and fog are done by EnvironmentAttributeProbeMixin.)
 * Nothing here touches the camera, so there is no screen shake.
 */
public final class VisualFx {

	private VisualFx() {
	}

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null || mc.isPaused() || p.isSpectator()) return;
		RandomSource r = p.getRandom();

		if (AuraClient.wings) wings(level, p, r);
		if (AuraClient.stars) shootingStar(level, p, r);
	}

	/** Overall wing size. */
	private static final double WING_SCALE = 0.50;
	private static final int FEATHER_COUNT = 7;

	// scratch values for the current tick (the game ticks on one thread)
	private static double sRx, sRz, sFx, sFz, sY, sFlap;

	/** Wing arm: rises from the shoulder in an arc (u = outwards, v = up). */
	private static double armU(double t) {
		return 1.5 * t;
	}

	private static double armV(double t) {
		return 1.3 * Math.sin(1.15 * t);
	}

	/**
	 * Feathered wing seen from behind: a curved black arm and a fan of long feathers hanging
	 * from it (black at the base, purple tips) - like an angel / raven wing.
	 */
	private static void wings(ClientLevel level, LocalPlayer p, RandomSource r) {
		if (p.tickCount % 2 != 0) return;
		double yaw = Math.toRadians(p.yBodyRot);
		sFx = -Math.sin(yaw);
		sFz = Math.cos(yaw);
		sRx = -Math.cos(yaw);
		sRz = -Math.sin(yaw);
		sY = p.getY() + (p.isCrouching() ? 1.15 : 1.40);
		sFlap = Math.sin(p.tickCount * 0.15) * 0.25;

		for (int side = -1; side <= 1; side += 2) {
			// arm
			for (int i = 0; i <= 9; i++) {
				double t = i / 9.0;
				point(level, p, side, armU(t), armV(t), false);
			}
			// feathers: start on the arm, hang down and slightly outwards
			for (int k = 0; k < FEATHER_COUNT; k++) {
				double t = (k + 1) / (double) (FEATHER_COUNT + 1);
				double bu = armU(t);
				double bv = armV(t);
				double len = 0.8 + 1.5 * Math.sin(Math.PI * Math.min(1.0, t * 1.15));
				double du = 0.28 + 0.25 * t;
				double dv = -1.0;
				double norm = Math.sqrt(du * du + dv * dv);
				du /= norm;
				dv /= norm;
				int steps = 6;
				for (int i = 1; i <= steps; i++) {
					double l = len * i / steps;
					point(level, p, side, bu + du * l, bv + dv * l, i >= steps - 1);
				}
			}
		}
	}

	private static void point(ClientLevel level, LocalPlayer p, int side, double u, double v, boolean purple) {
		u *= WING_SCALE;
		v *= WING_SCALE;
		// flap = rotation of the wing plane around the shoulder
		double cu = u * Math.cos(sFlap) - v * Math.sin(sFlap);
		double cv = u * Math.sin(sFlap) + v * Math.cos(sFlap);
		double back = 0.42 + 0.10 * cu;
		double x = p.getX() + sRx * side * (0.10 + cu) - sFx * back;
		double z = p.getZ() + sRz * side * (0.10 + cu) - sFz * back;
		double y = sY + cv;
		level.addParticle(purple ? ParticleTypes.WITCH : ParticleTypes.SQUID_INK, x, y, z, 0.0, 0.0, 0.0);
	}

	/** Every now and then a bright streak crosses the sky above the player. */
	private static void shootingStar(ClientLevel level, LocalPlayer p, RandomSource r) {
		if (r.nextInt(240) != 0) return;
		double ang = r.nextDouble() * Math.PI * 2.0;
		double d = 12.0 + r.nextDouble() * 10.0;
		double sx = p.getX() + Math.cos(ang) * d;
		double sz = p.getZ() + Math.sin(ang) * d;
		double sy = p.getY() + 18.0 + r.nextDouble() * 8.0;

		double dirAng = ang + Math.PI / 2.0 + (r.nextDouble() - 0.5);
		double dx = Math.cos(dirAng);
		double dz = Math.sin(dirAng);
		double dy = -0.35;

		for (int i = 0; i < 24; i++) {
			double t = i * 0.7;
			level.addParticle(ParticleTypes.END_ROD,
					sx + dx * t, sy + dy * t, sz + dz * t,
					dx * 0.35, dy * 0.35, dz * 0.35);
		}
	}
}
