package ram.talia.hexal.common.casting.actions.spells.motes

import at.petrak.hexcasting.api.casting.castables.ConstMediaAction
import at.petrak.hexcasting.api.casting.eval.CastingEnvironment
import at.petrak.hexcasting.api.casting.iota.Iota
import at.petrak.hexcasting.api.casting.iota.ListIota
import at.petrak.hexcasting.api.casting.iota.NullIota
import at.petrak.hexcasting.api.casting.mishaps.MishapInvalidIota
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.CraftingInput
import net.minecraft.world.item.crafting.RecipeType
import ram.talia.hexal.MoteConfig
import ram.talia.hexal.api.boundStorage
import ram.talia.hexal.api.casting.castables.UserDataConstMediaAction
import ram.talia.hexal.api.casting.iota.MoteIota
import ram.talia.hexal.api.casting.mishaps.MishapNoBoundStorage
import ram.talia.hexal.api.mediafieditems.ItemRecord
import ram.talia.hexal.api.mediafieditems.MediafiedItemManager
import ram.talia.moreiotas.api.casting.iota.ItemStackIota
import java.util.UUID

object OpCraftMote : UserDataConstMediaAction {
    override val argc = 1
    override val mediaCost get() = MoteConfig.craftItemCost

    override fun execute(args: List<Iota>, storage: UUID?, env: CastingEnvironment): List<Iota> {
        if (args[0] is NullIota) return listOf(ListIota(emptyList()))
        val destination = MediafiedItemManager.getStorage(env.boundStorage(storage))?.get()
            ?: throw MishapNoBoundStorage("storage_unloaded")
        val grid = craftingGrid(args[0]).map { value ->
            when (value) {
                is MoteIota -> value.selfOrNull()
                is NullIota -> null
                else -> throw MishapInvalidIota.of(args[0], 0, "crafting_recipe")
            }
        }
        val used = grid.filterNotNull()
        if (used.isEmpty()) throw MishapInvalidIota.of(args[0], 0, "crafting_recipe")
        if (used.map(MoteIota::getItemIndex).toSet().size != used.size) {
            throw MishapInvalidIota.of(args[0], 0, "mote_duplicated")
        }

        val products = recipeProducts(grid.map { it?.record?.toStack() ?: ItemStack.EMPTY }, env)
        val repetitions = used.minOf(MoteIota::getCount)
        val records = products.map { stack ->
            ItemRecord(stack).copy(count = repetitions.coerceAtMost(Long.MAX_VALUE / stack.count) * stack.count)
        }
        val outputs = destination.assignItems(records) ?: return listOf(ListIota(emptyList()))
        if (outputs.isNotEmpty()) used.forEach { it.removeItems(repetitions) }

        return listOf(ListIota(outputs.map(::MoteIota)))
    }
}

object OpCraftMotePreview : ConstMediaAction {
    override val argc = 1

    override fun execute(args: List<Iota>, env: CastingEnvironment): List<Iota> {
        if (args[0] is NullIota) return listOf(ListIota(emptyList()))
        val grid = craftingGrid(args[0]).map { value ->
            when (value) {
                is MoteIota -> value.record?.toStack() ?: ItemStack.EMPTY
                is ItemStackIota -> value.itemStack.copyWithCount(1)
                is NullIota -> ItemStack.EMPTY
                else -> throw MishapInvalidIota.of(args[0], 0, "crafting_recipe")
            }
        }
        if (grid.all(ItemStack::isEmpty)) throw MishapInvalidIota.of(args[0], 0, "crafting_recipe")
        return listOf(ListIota(recipeProducts(grid, env).map(ItemStackIota::createFiltered)))
    }
}

private fun craftingGrid(input: Iota): List<Iota> {
    val rows = if (input is ListIota) input.list else listOf(input)
    val grid: MutableList<Iota> = MutableList(9) { NullIota() }
    if (rows.size > 3) throw MishapInvalidIota.of(input, 0, "crafting_recipe")
    for ((row, rowValue) in rows.withIndex()) {
        val cells = if (rowValue is ListIota) rowValue.list else listOf(rowValue)
        if (cells.size > 3) throw MishapInvalidIota.of(input, 0, "crafting_recipe")
        for ((column, cell) in cells.withIndex()) grid[row * 3 + column] = cell
    }
    return grid
}

private fun recipeProducts(grid: List<ItemStack>, env: CastingEnvironment): List<ItemStack> {
    val crafting = CraftingInput.of(3, 3, grid)
    val recipe = env.world.server.recipeManager.getRecipeFor(RecipeType.CRAFTING, crafting, env.world).orElse(null)?.value()
        ?: return emptyList()
    val result = recipe.assemble(crafting)
    if (result.isEmpty) return emptyList()
    return listOf(result) + recipe.getRemainingItems(crafting).filterNot(ItemStack::isEmpty)
}
