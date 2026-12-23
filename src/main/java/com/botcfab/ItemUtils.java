package com.botcfab;

import com.botcfab.classes.BotcRole;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeverBlock;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.*;
import net.minecraft.data.SnbtProvider;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.DyeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.predicate.item.CustomDataPredicate;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.text.NbtTextContent;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import net.minecraft.util.DyeColor;
import net.minecraft.util.Formatting;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.*;
import java.util.function.Predicate;

import static com.botcfab.FormattingHelper.*;

public class ItemUtils {
    /**
     * Sets a custom display name on an ItemStack.
     *
     * @param item The ItemStack to rename.
     * @param name The Text component to set as the display name.
     * @return The same ItemStack with the name applied.
     */
    public static ItemStack setCustomName(ItemStack item, Text name) {
        if (item == null || name == null) {
            throw new IllegalArgumentException("ItemStack and name must not be null");
        }

        // Rename using components
        item.set(DataComponentTypes.CUSTOM_NAME, name);

        return item;
    }

    public static ItemStack setCustomLore(ItemStack item, Text lore, TextColor colour) {
        if (item == null || lore == null) {
            throw new IllegalArgumentException("ItemStack and lore must not be null");
        }
        List<Text> loreList = List.of(lore);
        List<Text> styleList = List.of(lore.copy().setStyle(Style.EMPTY.withColor(colour))); //Add colour to styled list
        // change lore using components
        item.get(DataComponentTypes.LORE);
        LoreComponent loreComp = new LoreComponent(loreList,styleList);
        item.set(DataComponentTypes.LORE, loreComp);

        return item;
    }

    public static ItemStack setPlayerHead(ServerPlayerEntity owner, String colour) {
        if (owner == null) {
            return setCustomName(getWoolFromColour(colour),Text.literal("Invalid owner"));
        }
        ItemStack item = new ItemStack(Items.PLAYER_HEAD);

        ProfileComponent profile = new ProfileComponent(owner.getGameProfile());
        Text name = Text.literal("⬛ ").setStyle(Style.EMPTY.withColor(TextColor.fromRgb(getColourHex(colour))))  // Square with colour
                .append(owner.getStyledDisplayName().copy()) //Add name text
                .append(Text.literal(" - " + colour));

        // Apply the CustomNameComponent via components
        item.set(DataComponentTypes.CUSTOM_NAME, name);
        item.set(DataComponentTypes.PROFILE, profile);

        return item;
    }

    static void placeLever(ServerWorld world, BlockPos pos, Direction facing, BlockFace wallSide) {
        if (world == null || world.isClient) return;

        LeverBlock lever = (LeverBlock) Blocks.LEVER;
        // Create the desired lever block state
        var state = lever.getDefaultState()
                //.with(Properties.HORIZONTAL_FACING, facing)
                .with(LeverBlock.FACING, facing)
                .with(LeverBlock.FACE, wallSide)
                .with(Properties.POWERED, false); // default off

        // Place it in the world
        world.setBlockState(pos, state, Block.NOTIFY_ALL);
    }

    static private void placeSign(ServerWorld world, BlockPos pos, Text text, String colour) {
        SignBlockEntity sign = (SignBlockEntity) world.getBlockEntity(pos);
        if (sign != null) {
            Text[] signPlayerName = new Text[]{
                    Text.literal(""),
                    text, // Replace line 2 with player name, leave other lines empty
                    Text.literal(""),
                    Text.literal("")
            };

            //Format the sign text player name with colour
            SignText formatText = new SignText(signPlayerName, signPlayerName, DyeColor.byName(colour, DyeColor.BLACK), true);
            sign.setText(formatText, true);
            sign.setWaxed(true);

            // Mark updated
            sign.markDirty();
            world.updateListeners(pos, sign.getCachedState(), sign.getCachedState(), 3);
        }
    }

    static void placeWallSign(ServerWorld world, BlockPos pos, Direction facing, Text text, String colour, BlockState type) {
        if (world == null) return;

        // Place a wall sign facing arg direction
        world.setBlockState(pos, type
                .with(Properties.HORIZONTAL_FACING, facing));

        placeSign(world,pos,text,colour);
    }

    static void placeStandingSign(ServerWorld world, BlockPos pos, int rotation, Text text, String colour) {
        if (world == null) return;

        // Place a dark oak standing sign facing arg direction
        world.setBlockState(pos, Blocks.DARK_OAK_SIGN.getDefaultState()
                .with(Properties.ROTATION, rotation));

        placeSign(world,pos,text,colour);
    }

    static void setColourBoots(ServerPlayerEntity p, String c){ //Give player boots with assigned colour
        //String colourRGB = Color.decode(Integer.toString(colourHex)).toString();
        ItemStack boots = new ItemStack(Items.LEATHER_BOOTS);
        boots.set(DataComponentTypes.UNBREAKABLE, new UnbreakableComponent(true)); //Should set to unbreakable
        //boots.addEnchantment((RegistryEntry<Enchantment>) Enchantments.BINDING_CURSE,1); //Might work?
        List<DyeItem> dyes = List.of(DyeItem.byColor(DyeColor.byName(c,DyeColor.LIME))); //Defaults to lime if colour not got from String
        ItemStack dyedBoots = DyedColorComponent.setColor(boots, dyes);
        p.equipStack(EquipmentSlot.FEET,dyedBoots); //Set equip slot FEET to boots item
        //OLD p.getInventory().setStack(36,dyedBoots); //36 is slot for boots, IDK why help
    }



    static ItemStack getWoolFromColour(String colour){
        return switch (colour) {
            case "black" -> new ItemStack(Items.BLACK_WOOL);
            case "yellow" -> new ItemStack(Items.YELLOW_WOOL);
            case "orange" -> new ItemStack(Items.ORANGE_WOOL);
            case "pink" -> new ItemStack(Items.PINK_WOOL);
            case "red" -> new ItemStack(Items.RED_WOOL);
            case "purple" -> new ItemStack(Items.PURPLE_WOOL);
            case "brown" -> new ItemStack(Items.BROWN_WOOL);
            case "green" -> new ItemStack(Items.GREEN_WOOL);
            case "white" -> new ItemStack(Items.WHITE_WOOL);
            case "blue" -> new ItemStack(Items.BLUE_WOOL);
            case "cyan" -> new ItemStack(Items.CYAN_WOOL);
            case "gray" -> new ItemStack(Items.GRAY_WOOL);
            case "light_blue" -> new ItemStack(Items.LIGHT_BLUE_WOOL);
            case "magenta" -> new ItemStack(Items.MAGENTA_WOOL);
            case "light_gray" -> new ItemStack(Items.LIGHT_GRAY_WOOL);
            case "lime" -> new ItemStack(Items.LIME_WOOL);
            default -> null;
        };
    }
    static ItemStack getGlassFromColour(String colour){
        return switch (colour) {
            case "black" -> new ItemStack(Items.BLACK_STAINED_GLASS);
            case "yellow" -> new ItemStack(Items.YELLOW_STAINED_GLASS);
            case "orange" -> new ItemStack(Items.ORANGE_STAINED_GLASS);
            case "pink" -> new ItemStack(Items.PINK_STAINED_GLASS);
            case "red" -> new ItemStack(Items.RED_STAINED_GLASS);
            case "purple" -> new ItemStack(Items.PURPLE_STAINED_GLASS);
            case "brown" -> new ItemStack(Items.BROWN_STAINED_GLASS);
            case "green" -> new ItemStack(Items.GREEN_STAINED_GLASS);
            case "white" -> new ItemStack(Items.WHITE_STAINED_GLASS);
            case "blue" -> new ItemStack(Items.BLUE_STAINED_GLASS);
            case "cyan" -> new ItemStack(Items.CYAN_STAINED_GLASS);
            case "gray" -> new ItemStack(Items.GRAY_STAINED_GLASS);
            case "light_blue" -> new ItemStack(Items.LIGHT_BLUE_STAINED_GLASS);
            case "magenta" -> new ItemStack(Items.MAGENTA_STAINED_GLASS);
            case "light_gray" -> new ItemStack(Items.LIGHT_GRAY_STAINED_GLASS);
            case "lime" -> new ItemStack(Items.LIME_STAINED_GLASS);
            default -> null;
        };
    }

    static void givePlayerStorytellerItems(ServerPlayerEntity player){
        ArrayList<ItemStack> items = new ArrayList<>();
        ItemStack grimoire = setCustomName(new ItemStack(Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE),Text.literal("Grimoire"));
        grimoire.set(DataComponentTypes.RARITY, Rarity.EPIC);
        grimoire.remove(DataComponentTypes.HIDE_TOOLTIP); //Might not do anything
        items.add(grimoire);

        ItemStack accuseStick = setCustomName(new ItemStack(Items.BREEZE_ROD),Text.literal("Accusation Stick"));
        accuseStick.set(DataComponentTypes.RARITY, Rarity.RARE);
        items.add(accuseStick);

        ItemStack playerOrder = setCustomName(new ItemStack(Items.PAPER),Text.literal("Get Player Order"));
        playerOrder.set(DataComponentTypes.RARITY, Rarity.UNCOMMON);
        items.add(playerOrder);

        for (ItemStack i:items){
            if (!player.getInventory().insertStack(i))
            {
                player.sendMessage(Text.literal("Not enough space in inventory for items! Please make space and run the command again"));
                return;
            }
        }
    }

    static void givePlayerGameItems(ServerPlayerEntity player){
        ArrayList<ItemStack> items = new ArrayList<>();
        //Return home item
        ItemStack returnHome = setCustomName(new ItemStack(Items.HEART_POTTERY_SHERD),Text.literal("Return home"));
        returnHome.set(DataComponentTypes.RARITY, Rarity.RARE);
        returnHome.remove(DataComponentTypes.HIDE_TOOLTIP); //Might not do anything
        items.add(returnHome);

        //Travel to minigames item
        ItemStack minigameCompass = setCustomName(new ItemStack(Items.RECOVERY_COMPASS),Text.literal("Go to Minigames"));
        minigameCompass.set(DataComponentTypes.RARITY, Rarity.RARE);
        items.add(minigameCompass);

        //Show player order item
        ItemStack playerOrder = setCustomName(new ItemStack(Items.PAPER),Text.literal("Get Player Order"));
        playerOrder.set(DataComponentTypes.RARITY, Rarity.UNCOMMON);
        items.add(playerOrder);

        //Note-taking item
        ItemStack noteBook = new ItemStack(Items.WRITABLE_BOOK);
        noteBook.set(DataComponentTypes.RARITY, Rarity.RARE);
        items.add(noteBook);

        //Toggle role show item
        ItemStack netherstar = setCustomName(new ItemStack(Items.NETHER_STAR),Text.literal("Toggle show role"));
        netherstar = setCustomLore(netherstar, Text.literal("Right click to hide role display, place in off-hand to show."),TextColor.fromFormatting(Formatting.GRAY)); //Set Lore of nether star to role description
        netherstar.set(DataComponentTypes.RARITY, Rarity.EPIC);
        items.add(netherstar);

        for (ItemStack i:items){
            if (!player.getInventory().contains(i)) { //Checks if player already has item
                if (!player.getInventory().insertStack(i)) { //Checks if
                    player.sendMessage(Text.literal("Not enough space in inventory for items! Please make space and run the command again"));
                    return;
                }
            }
        }
    }

    static void givePlayerRole(ServerPlayerEntity player, BotcRole role){
        ItemStack netherstar = new ItemStack(Items.NETHER_STAR);

        //Supposed to remove old nether stars
        for (int i = 0; i < player.getInventory().size();i++){
            if (player.getInventory().getStack(i).isOf(Items.NETHER_STAR)){
                player.getInventory().removeStack(i);
            }
        }

        netherstar = setCustomName(netherstar, formatRoleName(role)); //Set name of nether star to role
        netherstar = setCustomLore(netherstar, formatRoleDesc(role),TextColor.fromFormatting(Formatting.GRAY)); //Set Lore of nether star to role description

        player.getInventory().insertStack(netherstar);
    }

    static void setPlayerHat(ServerPlayerEntity player){
        ItemStack handItem = player.getMainHandStack();
        if (!handItem.isEmpty()) {
            if (player.getEquippedStack(EquipmentSlot.HEAD).isEmpty()) //If head slot is empty
                player.equipStack(EquipmentSlot.HEAD,handItem);
        }

    }
}