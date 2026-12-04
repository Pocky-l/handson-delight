package com.pockyl.handson_delight.client;

import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * What the kettle stations' camera sees of the kettle's inside, and where a cup brought to the kettle is filled. The opening is a
 * 4 px hole in the top seen from aslant, so the floor is never seen and the liquid only just under it, towards the back: what steeps
 * is laid where the line of sight through the opening meets it. No client classes, so that game tests reach it.
 */
public final class KettleSight {
    /** The scenes' camera, scene pixels (kettle.json, youkai_kettle.json). */
    public static final Vector3f CAMERA = new Vector3f(-16.52F, 31.09F, -20.52F);
    /** The opening's top, pixels over the kettle's floor, and how far it reaches from the middle. */
    public static final float TOP = 7.0F;
    public static final float OPENING = 2.0F;
    /** Where the drink stands in a full kettle, pixels over the bottom of its block. */
    public static final float FULL = 5.5F;
    /** How far from the middle a thing steeping may lie: the inner walls are 4 px out, a thing is 3 px across. */
    public static final float ROOM = 2.5F;
    /** Where the things steeping lie about the spot the opening shows, pixels (two in Farmer's Respite's kettle, four in Youkai's). */
    private static final float[][] STEEP_AT = {{-0.9F, 0.5F}, {0.8F, -0.6F}, {0.7F, 1.0F}, {-0.7F, -1.0F}};
    public static final int STEEPING = STEEP_AT.length;
    /** How far under the surface what steeps floats, and how much deeper it settles as it soaks; deeper, the rim would hide it. */
    public static final float AFLOAT = 0.15F;
    public static final float SOAKED = 0.6F;

    private KettleSight() {
    }

    /**
     * Where the line of sight from the camera through the middle of the opening is at height {@code y}, in the kettle's own frame
     * (pixels from its middle, its y up); {@code kettle} takes that frame into the scene.
     */
    public static Vector3f inSight(Matrix4fc kettle, float y) {
        Vector3f top = kettle.transformPosition(new Vector3f(0.0F, TOP, 0.0F));
        Vector3f look = new Vector3f(top).sub(CAMERA);
        if (look.y > -1.0E-3F) {
            return new Vector3f(0.0F, y, 0.0F);
        }
        Vector3f point = look.mul((TOP - y) / -look.y).add(top);
        return new Matrix4f(kettle).invert().transformPosition(point);
    }

    /** Where thing {@code index} steeping lies at height {@code y}, in the kettle's frame: about the spot seen there, inside the walls. */
    public static Vector3f steepAt(Matrix4fc kettle, float y, int index) {
        Vector3f seen = inSight(kettle, y);
        float[] about = STEEP_AT[index % STEEP_AT.length];
        return new Vector3f(Mth.clamp(seen.x + about[0], -ROOM, ROOM), y, Mth.clamp(seen.z + about[1], -ROOM, ROOM));
    }

    /** Whether the camera sees the point {@code local} of the kettle's frame through the opening, past its rim. */
    public static boolean seenThroughOpening(Matrix4fc kettle, Vector3fc local) {
        Vector3f eye = new Matrix4f(kettle).invert().transformPosition(new Vector3f(CAMERA));
        if (eye.y <= TOP || local.y() >= TOP) {
            return false;
        }
        float t = (eye.y - TOP) / (eye.y - local.y());
        float x = Mth.lerp(t, eye.x, local.x());
        float z = Mth.lerp(t, eye.z, local.z());
        return Math.abs(x) <= OPENING && Math.abs(z) <= OPENING;
    }

    /**
     * Whether a cup brought to {@code node} is filled at the spout: always at the spout; anywhere else on the kettle only while no brew
     * goes on, whose liquid (Farmer's Respite's long and strong teas are brewed of a tea) a click meant for the kettle must not take, and
     * only a cup that does not go in itself ({@code dropsIn}: a milk bottle a recipe steeps).
     */
    public static boolean fillsAt(String node, boolean brewing, boolean dropsIn) {
        return "spout".equals(node) || !brewing && !dropsIn;
    }
}
