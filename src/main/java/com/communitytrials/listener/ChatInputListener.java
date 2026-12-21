package com.communitytrials.listener;

import com.communitytrials.util.ChatInputManager;
import com.communitytrials.util.MessageUtil;
import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public class ChatInputListener implements Listener {

    private final ChatInputManager chatInputManager;

    public ChatInputListener(ChatInputManager chatInputManager) {
        this.chatInputManager = chatInputManager;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        if (!chatInputManager.isAwaiting(event.getPlayer().getUniqueId())) {
            return;
        }
        String message = MessageUtil.plain(event.message());
        if (chatInputManager.handle(event.getPlayer().getUniqueId(), message)) {
            event.setCancelled(true);
        }
    }
}
