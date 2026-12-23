package com.botcfab;

import com.botcfab.classes.BotcGame;
import com.botcfab.classes.BotcPlayer;
import com.botcfab.classes.BotcRole;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BlockFace;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.scoreboard.ServerScoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.botcfab.BotcFab.*;
import static com.botcfab.ItemUtils.*;

public class PlayerUtils {

    static void resetPlayer(@NotNull PlayerEntity player) { //Removes all game based tags from a player
        for (String tag : ALL_GAME_TAGS) {
            player.removeCommandTag(tag);
        }
        for (String tag : POSSIBLE_COLOURS) {
            player.removeCommandTag(tag);
        }
    }

    static void hardResetPlayer(@NotNull PlayerEntity player) { //Removes all game based and player based tags from a player
        for (String tag : ALL_TAGS) {
            player.removeCommandTag(tag);
        }
        for (String tag : POSSIBLE_COLOURS) {
            player.removeCommandTag(tag);
        }
    }

    static void removeTagAllPlayers(String tag, MinecraftServer srv){
        List<ServerPlayerEntity> playerList = srv.getPlayerManager().getPlayerList();
        if (playerList != null) {
            for (ServerPlayerEntity p : playerList) {
                p.removeCommandTag(tag);
            }
        }
    }

    static String getColourFromPlayer(ServerPlayerEntity player){
        if (currentGame != null) {
            BotcPlayer playerClass = currentGame.findPlayer(player);
            if (playerClass != null) {
                return playerClass.getColour();
            }
        }
        return ""; //Default return if errors
    }

    static void accusePlayer(BotcPlayer accusedPlayer, BotcGame game){
        for (BotcPlayer p:game.getPlayers()) {
            p.removedAccused();
        }
        if (game.getStoryteller().isAccused()){
            game.getStoryteller().removedAccused();
        }
        accusedPlayer.markAccused();
    }

    static void markPlayerDemonKill(BotcPlayer player){
        if (!player.isDead()) { //If player already dead, do not tag for announce.
            player.addKillFlag();
        }
    }

    static void markPlayerRevived(BotcPlayer player){
        if (player.isDead()) { //If player still alive do not mark for revival
            player.addReviveFlag();
        }
    }

    static void killPlayer(BotcPlayer player){
        ServerPlayerEntity p = player.getPlayer();
        ServerWorld world = p.getServerWorld();
        ServerScoreboard scoreboard = world.getServer().getScoreboard();
        if (!player.isDead()) {
            player.killPlayer();
            updateVoteStatus(world,player);
            createOrSetAliveDisplay(scoreboard);
            sendMessageToPlayers(getEventText(p,DEATH_FLAG) ,world.getPlayers());
        }
        else {
            world.getServer().getCommandSource().sendFeedback(() -> Text.literal("They're already dead :("),false);
        }
    }

    static void revivePlayer(BotcPlayer player){
        ServerPlayerEntity p = player.getPlayer();
        ServerWorld world = p.getServerWorld();
        ServerScoreboard scoreboard = world.getServer().getScoreboard();
        if (player.isDead()) {
            player.revivePlayer();
            updateVoteStatus(world,player);
            createOrSetAliveDisplay(scoreboard);
            sendMessageToPlayers(getEventText(p,REVIVE_FLAG) ,world.getPlayers());
        }
        else {
            world.getServer().getCommandSource().sendFeedback(() -> Text.literal("They're already alive :)"),false);
        }
    }

    static void executePlayer(BotcPlayer gamePlayer){
        ServerPlayerEntity player = gamePlayer.getPlayer();
        gamePlayer.changeExecutionStatus(true);
        ServerWorld world = player.getServerWorld();
        MinecraftServer srv = world.getServer();
        ServerScoreboard scoreboard = srv.getScoreboard();
        playersLockedToSeats = false;
        executionInProgress = true;
        switch (mapSelected) {
            case DEFAULT_MAP:
                tp(player, EXECUTE_POS.down(1)); //tp executed player to the block
                world.setBlockState(EXECUTE_POS.up(200), Blocks.ANVIL.getDefaultState()); //create anvil 50 blocks up above execution
                break;
            case SCHOOL_MAP:
                //Teleport player next to pit so they can jump in for fun, if they not already in range
                Vec3d murderZone = new Vec3d(EXECUTE_POS.getX()+0.5, EXECUTE_POS.getY(), EXECUTE_POS.getZ()+0.5); //Get centre of block
                double distance = player.getPos().squaredDistanceTo(murderZone); //should work with vec3d now
                if (distance > 6) {
                    tp(player,EXECUTE_POS.north(3));
                }
                //Open hole
                world.setBlockState(new BlockPos(454,3,156), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(455,3,156), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(456,3,156), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(454,3,157), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(455,3,157), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(456,3,157), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(454,3,158), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(455,3,158), Blocks.AIR.getDefaultState());
                world.setBlockState(new BlockPos(456,3,158), Blocks.AIR.getDefaultState());
                //particles
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.FALLING_DUST, Blocks.WHITE_WOOL.getDefaultState()), EXECUTE_POS.getX()+0.5, EXECUTE_POS.getY()-0.2, EXECUTE_POS.getZ()+0.5, 15, 1.5, 0.8, 1.5, 0.1);
                break;
            case CIRCUS_MAP:
                tp(player, EXECUTE_POS); //tp executed player to the cannon
                //HIATUS Start timer for levitation and open circus roof
                world.setBlockState(EXECUTE_POS.up(250), Blocks.ANVIL.getDefaultState()); //create anvil 50 blocks up above execution
                break;
            case WINTER_MAP:
                tp(player, EXECUTE_POS); //tp executed player to the centre
                world.setBlockState(EXECUTE_POS.up(20), Blocks.AIR.getDefaultState()); //remove support for dripstone
                break;
            case CITY_MAP:
                //TODO Write execution code for CITY
                world.setBlockState(EXECUTE_POS, Blocks.REDSTONE_BLOCK.getDefaultState()); //Set redstone execution trigger for command blocks.
                break;
        }
        createOrSetAliveDisplay(scoreboard);
    }

    static void updateVoteStatus(ServerWorld world, BotcPlayer player){
        //Update vote marker and lamp for all players by checking tags
        String playerColour = player.getColour();
        //Replace lamps
        if (playerColour != null) {
            if (!player.isDead()) { //If player not dead
                world.setBlockState(mapCoords.get(playerColour).blockUnderLever, Blocks.GOLD_BLOCK.getDefaultState());
                world.setBlockState(mapCoords.get(playerColour).lampsVoteMarker, Blocks.WAXED_COPPER_BULB.getDefaultState());
                //Add back lever in case of revivals
                switch (mapSelected) {
                    case DEFAULT_MAP: //Levers face different ways on maps
                        switch (playerColour) {
                            case "black", "cyan", "white":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.EAST, BlockFace.FLOOR);
                                break;
                            case "yellow", "pink", "gray":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.SOUTH, BlockFace.FLOOR);
                                break;
                            case "orange", "red", "brown":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.WEST, BlockFace.FLOOR);
                                break;
                            case "purple", "green", "blue":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.NORTH, BlockFace.FLOOR);
                                break;
                        }
                        break;
                    case SCHOOL_MAP:
                        placeLever(world, mapCoords.get(playerColour).lever, Direction.NORTH, BlockFace.FLOOR);
                        break;
                    case WINTER_MAP: //Levers face different ways on maps
                        switch (playerColour) {
                            case "green", "cyan":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.WEST, BlockFace.FLOOR);
                                break;
                            case "blue", "magenta":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.NORTH, BlockFace.FLOOR);
                                break;
                            case "pink", "red":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.EAST, BlockFace.FLOOR);
                                break;
                            case "orange", "yellow":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.SOUTH, BlockFace.FLOOR);
                                break;
                        }
                        break;
                    case CITY_MAP: //Lever directions for city map
                        switch (playerColour) {
                            case "white", "red", "orange", "yellow", "lime", "green":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.EAST, BlockFace.FLOOR);
                                break;
                            case "cyan", "light_blue", "blue", "magenta", "purple", "pink":
                                placeLever(world, mapCoords.get(playerColour).lever, Direction.WEST, BlockFace.FLOOR);
                                break;
                        }
                        break;
                    default:
                        placeLever(world, mapCoords.get(playerColour).lever, Direction.SOUTH, BlockFace.FLOOR);
                        break;
                }
            } else {
                if (player.hasGhostVote()) { //Player has ghost vote, iron block and oxidised copper
                    world.setBlockState(mapCoords.get(playerColour).blockUnderLever, Blocks.IRON_BLOCK.getDefaultState());
                    world.setBlockState(mapCoords.get(playerColour).lampsVoteMarker, Blocks.WAXED_OXIDIZED_COPPER.getDefaultState());
                } else { //If player doesn't have ghost vote and dead, disable vote
                    world.setBlockState(mapCoords.get(playerColour).blockUnderLever, Blocks.NETHERITE_BLOCK.getDefaultState()); //Set player indicator to netherite
                    world.setBlockState(mapCoords.get(playerColour).lampsVoteMarker, Blocks.COAL_BLOCK.getDefaultState()); //Disable ghost vote after use by setting to coal
                    world.setBlockState(mapCoords.get(playerColour).lever, Blocks.AIR.getDefaultState()); //Remove lever
                }
            }
        }
    }

    static ServerPlayerEntity getPlayerFromSource(CommandContext<ServerCommandSource> context){
        ServerCommandSource src = context.getSource();
        MinecraftServer srv = src.getServer();
        PlayerManager playerMgr = srv.getPlayerManager();
        String name = StringArgumentType.getString(context, "player_name"); //Gets player name from command
        ServerPlayerEntity target = playerMgr.getPlayer(name);
        if (target == null) {
            System.out.println("Couldn't find player");
            return null;
        } else return target;
    }

    static void onAddSpectator(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity specTarget = getPlayerFromSource(context);
        if (specTarget == null) {
            return;
        }

        hardResetPlayer(specTarget);
        specTarget.addCommandTag(SPEC);
        specTarget.changeGameMode(GameMode.SPECTATOR);
        System.out.println("Added player " + specTarget.getNameForScoreboard() +" to spectators");
    }

    static void onAddPlayer(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity playerTarget = getPlayerFromSource(context);
        if (playerTarget == null) {
            return;
        }

        hardResetPlayer(playerTarget);
        playerTarget.addCommandTag(PLAYER);
        playerTarget.changeGameMode(GameMode.ADVENTURE);
        System.out.println("Added player " + playerTarget.getNameForScoreboard() +" to players");
    }

    static void onAddTraveller(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity playerTarget = getPlayerFromSource(context);
        if (playerTarget == null) {
            return;
        }

        hardResetPlayer(playerTarget);
        playerTarget.addCommandTag(TRAVELLER);
        playerTarget.changeGameMode(GameMode.ADVENTURE);
        System.out.println("Added player " + playerTarget.getNameForScoreboard() +" to travellers");
    }

    static void sendMessageToPlayers(Text messageText, List<ServerPlayerEntity> playerList){
        for (ServerPlayerEntity p:playerList){
            p.sendMessage(messageText);
        }
    }


    static void showTitle(ServerPlayerEntity player, Text titleText){
        player.networkHandler.sendPacket(new TitleS2CPacket(titleText));
    }
    static void showSubtitle(ServerPlayerEntity player, Text subtitleText){ //DOES NOT WORK CORRECTLY??
        player.networkHandler.sendPacket(new SubtitleS2CPacket(subtitleText));
    }
    static void showActionBar(ServerPlayerEntity player, Text actionText){
        player.sendMessage(actionText,true);
    }

    static void tp(ServerPlayerEntity player, BlockPos destination){ //teleports player to BlockPos by converting to x,y,z
        player.teleport(destination.getX()+0.5,destination.getY(),destination.getZ()+0.5,false); //0.5 for centre of block
    }

    static void teleportPlayers(String location, BotcGame game){
        //location either "home" or "vote"
        String colour;
        switch (location){
            case "home","house","dorm":
                for (BotcPlayer player : game.getPlayers()) {
                    ServerPlayerEntity p = player.getPlayer();
                    colour = player.getColour();
                    if (!Objects.equals(colour, "")) {
                        tp(p, mapCoords.get(colour).homeInside); //teleport player to coords
                    }
                    if (player.isStoryteller()){
                        tp(p,EXECUTE_POS);//Teleport storyteller to execution point
                    }
                }
                break;
            case "vote","chair","town":
                for (BotcPlayer player : game.getPlayers()) {
                    ServerPlayerEntity p = player.getPlayer();
                    colour = player.getColour();
                    if (!Objects.equals(colour, "")) {
                        tp(p, mapCoords.get(colour).chair.up(1)); //Needs to go up 1 so space isn't occupied
                    }
                }
                //Leave vc groups for town square
                // this needs to only run once, otherwise console spams
                //world.setBlockState(TOWN_VC_TRIGGER_POS, Blocks.REDSTONE_BLOCK.getDefaultState());
                break;
            case "legion","evil":
                for (BotcPlayer player : game.getPlayers()) {
                    BotcRole role = player.getRole();
                    if (role != null) {
                        if (!Objects.equals(role.getId(), "marionette") && (Objects.equals(role.getTeam(), "minion") || Objects.equals(role.getTeam(), "demon"))) {
                            //If player is demon/minion and not marionette, tp to evil room
                            tp(player.getPlayer(), EVIL_ROOM_POS);
                        }
                    }
                }
                break;
        }
    }

    static int leaveMinigames(CommandContext<ServerCommandSource> context){ //Teleports player back to home
        ServerPlayerEntity player = context.getSource().getPlayer(); //might need to change to take input player
        if (player != null) {
            String colour = getColourFromPlayer(player);
            if (!Objects.equals(colour, "")) {
                tp(player, mapCoords.get(colour).homeInside);
            } else {
                //If no colour found, tp to execution point.
                tp(player, EXECUTE_POS);
            }
            return 1;
        } else {
            return 0;
        }
    }

    static int gotoMinigames(ServerPlayerEntity player){ //Teleports player to minigames room
        if (player != null) {
            tp(player, MINIGAMES_POS);
            return 1;
        } else {
            return 0;
        }
    }
}
