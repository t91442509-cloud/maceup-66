package kr.maceup;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class MaceUp extends JavaPlugin {
    private Game game;

    @Override
    public void onEnable() {
        Items items = new Items(this);
        game = new Game(this, items);
        Listeners listeners = new Listeners(this, game, items);
        getServer().getPluginManager().registerEvents(listeners, this);
        Bukkit.getScheduler().runTaskTimer(this, game::tick, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(this, listeners::refreshSpectators, 5L, 5L);
    }

    @Override
    public void onDisable() {
        if (game != null) game.stop();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) return false;
        if (command.getName().equals("game")) {
            boolean test = args[0].equalsIgnoreCase("test");
            if (test || args[0].equalsIgnoreCase("start")) {
                World world = sender instanceof Player p ? p.getWorld() : Bukkit.getWorlds().get(0);
                if (world.getEnvironment() != World.Environment.NORMAL || !game.start(world, test))
                    sender.sendMessage("시작할 수 없습니다. (오버월드, start는 2명 이상, 진행 중 아님)");
                return true;
            }
            if (args[0].equalsIgnoreCase("skip")) {
                if (!game.running) {
                    sender.sendMessage("진행 중인 게임이 없습니다.");
                } else if (args.length >= 2) {
                    Player target = Bukkit.getPlayerExact(args[1]);
                    sender.sendMessage(target != null && game.release(target)
                            ? target.getName() + " 님의 스턴과 보호를 해제했습니다." : "참가 중인 닉네임을 입력하세요.");
                } else {
                    game.skipGrace();
                    Bukkit.getOnlinePlayers().forEach(game::release);
                    sender.sendMessage("무적, 스턴, 보호 시간을 모두 끝냈습니다.");
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("stop")) {
                game.stop();
                sender.sendMessage("게임을 종료했습니다.");
                return true;
            }
            return false;
        }
        if (args[0].equals("너프") || args[0].equalsIgnoreCase("nerf")) {
            Player target = args.length == 2 ? Bukkit.getPlayerExact(args[1]) : null;
            if (!sender.hasPermission("maceup.admin") || target == null) {
                sender.sendMessage("사용법: /mace 너프 닉네임 (OP 전용, 접속 중인 플레이어)");
                return true;
            }
            sender.sendMessage(game.toggleNerf(target)
                    ? target.getName() + " 님에게 너프를 적용했습니다. (나약함 I, 갑옷 제작 시 보호 3) 다시 입력하면 해제됩니다."
                    : target.getName() + " 님의 너프를 해제했습니다.");
            return true;
        }
        if (args[0].equalsIgnoreCase("menu") && sender instanceof Player p) {
            game.openMenu(p);
            return true;
        }
        if (args[0].equalsIgnoreCase("give") && args.length == 3 && sender.hasPermission("maceup.admin")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            PlayerData d = target == null ? null : game.data(target);
            int level;
            try {
                level = Integer.parseInt(args[2]);
            } catch (NumberFormatException ex) {
                return false;
            }
            if (d == null || !d.alive || level < 0 || level > PlayerData.BAN) {
                sender.sendMessage("게임 중인 참가자와 0~13 단계를 입력하세요.");
                return true;
            }
            if (target.getUniqueId().equals(game.banOwner)) {
                sender.sendMessage("밴 메이스 소유자의 단계는 바꿀 수 없습니다.");
            } else if (level == PlayerData.BAN) {
                if (game.banOwner == null) game.makeBanOwner(target);
                else sender.sendMessage("이미 밴 메이스 소유자가 있습니다.");
            } else {
                d.setLevel(level);
                game.sync(target, d);
                if (level == PlayerData.ENCHANT || level == PlayerData.SPECIAL) game.openMenu(target);
            }
            return true;
        }
        return false;
    }
}
