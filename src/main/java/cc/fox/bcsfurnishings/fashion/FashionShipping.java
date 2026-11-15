package cc.fox.bcsfurnishings.fashion;

/**
 * First freeze does not show fashion to players. Items, mixins, hide-armor
 * packets, and skin overlay stay registered so leftover stacks still render.
 * Flip this, drop {@code data/c/tags/item/hidden_from_recipe_viewers.json},
 * and raise {@code GachaLoot.WEIGHT_FASHION} (it is 0, so the pool cannot
 * roll even after this is true).
 */
public final class FashionShipping {
	public static final boolean VISIBLE = false;

	private FashionShipping() {
	}
}
