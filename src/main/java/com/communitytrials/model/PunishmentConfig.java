package com.communitytrials.model;

/**
 * Punishment settings. Defaults come from config.yml; values set in-game are stored as
 * overrides in data/goal.yml and take priority until reset.
 */
public class PunishmentConfig {

    private String defaultMessage;
    private String defaultCommand;
    private String messageOverride;
    private String commandOverride;

    public PunishmentConfig(String defaultMessage, String defaultCommand, String messageOverride, String commandOverride) {
        this.defaultMessage = defaultMessage;
        this.defaultCommand = defaultCommand;
        this.messageOverride = messageOverride;
        this.commandOverride = commandOverride;
    }

    public String getMessage() {
        return messageOverride != null ? messageOverride : defaultMessage;
    }

    public String getCommand() {
        String command = commandOverride != null ? commandOverride : defaultCommand;
        return command == null ? "" : command;
    }

    public void setDefaults(String message, String command) {
        this.defaultMessage = message;
        this.defaultCommand = command;
    }

    public String getMessageOverride() {
        return messageOverride;
    }

    public void setMessageOverride(String messageOverride) {
        this.messageOverride = messageOverride;
    }

    public String getCommandOverride() {
        return commandOverride;
    }

    public void setCommandOverride(String commandOverride) {
        this.commandOverride = commandOverride;
    }
}
