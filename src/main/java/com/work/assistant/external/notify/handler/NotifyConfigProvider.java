package com.work.assistant.external.notify.handler;

import com.work.assistant.biz.hrms.model.hrms.HrmsNotifyConfig;
import com.work.assistant.biz.hrms.repository.HrmsNotifyConfigRepository;
import com.work.assistant.external.notify.enums.NotifyType;
import com.work.assistant.external.notify.model.NotifyConfigInfo;
import org.springframework.stereotype.Component;

/**
 * 通知配置提供者。
 *
 * <p>从通知配置表读取渠道配置（钉钉 Webhook、PushPlus Token 等），
 * 按通知类型组装为 {@link NotifyConfigInfo}。
 *
 * @author work-assistant
 */
@Component
public class NotifyConfigProvider {

  private final HrmsNotifyConfigRepository hrmsNotifyConfigRepository;

  public NotifyConfigProvider(HrmsNotifyConfigRepository hrmsNotifyConfigRepository) {
    this.hrmsNotifyConfigRepository = hrmsNotifyConfigRepository;
  }

  public NotifyConfigInfo getNotifyConfig(NotifyType notifyType, String owner) {

    HrmsNotifyConfig config = hrmsNotifyConfigRepository.findByOwnerAndEnabledTrue(owner);
    if (config == null || Boolean.FALSE.equals(config.getEnabled())) {
      return null;
    }

    NotifyConfigInfo notifyConfigInfo = new NotifyConfigInfo();
    if (NotifyType.DING_TALK.equals(notifyType)) {
      notifyConfigInfo.setDingTalkUrl(config.getDingTalkUrl());
    }
    if (NotifyType.PUSH_PLUS.equals(notifyType)) {
      notifyConfigInfo.setPushPlusUrl(config.getPushPlusUrl());
      notifyConfigInfo.setPushPlusToken(config.getPushPlusToken());
    }
    return notifyConfigInfo;
  }
}
