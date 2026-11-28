package com.ashley.questcompat.mixin;
import com.ashley.questcompat.SecretTask;
import dev.ftb.mods.ftbquests.client.gui.quests.*;
import dev.ftb.mods.ftbquests.quest.Quest;
import dev.ftb.mods.ftbquests.quest.task.Task;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import java.util.*;
@Mixin(value=ViewQuestPanel.class,remap=false)
public abstract class SecretTaskPanelMixin {
    @Shadow @Final private QuestScreen questScreen;
    @Redirect(method="addWidgets",at=@At(value="INVOKE",target="Ldev/ftb/mods/ftbquests/quest/Quest;getTasks()Ljava/util/Collection;"))
    private Collection<Task> visible(Quest q){var file=dev.ftb.mods.ftbquests.client.ClientQuestFile.INSTANCE;if(file.canEdit())return q.getTasks();var visible=new ArrayList<Task>();for(var task:q.getTasks()){boolean complete=file.selfTeamData.isCompleted(task);if(!((SecretTask)task).crimequests$secret() || complete)visible.add(task);if(q.getRequireSequentialTasks() && !complete)break;}return visible;}
}
