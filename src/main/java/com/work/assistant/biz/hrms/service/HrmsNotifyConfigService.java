package com.work.assistant.biz.hrms.service;

import com.work.assistant.biz.hrms.metadata.HrmsNotifyConfigQueryResponse;
import com.work.assistant.biz.hrms.metadata.HrmsNotifyConfigSaveRequest;
import com.work.assistant.biz.hrms.metadata.convert.ToHrmsNotifyConfigQueryResponseConvert;
import com.work.assistant.biz.hrms.model.hrms.HrmsNotifyConfig;
import com.work.assistant.biz.hrms.model.hrms.convert.HrmsNotifyConfigConvert;
import com.work.assistant.biz.hrms.repository.HrmsNotifyConfigRepository;
import jakarta.transaction.Transactional;
import java.util.List;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;

/**
 * hr通知配置服务
 *
 * @author aidan.liu
 */
@Service
public class HrmsNotifyConfigService {

  private final HrmsNotifyConfigConvert hrmsNotifyConfigConvert;
  private final HrmsNotifyConfigRepository hrmsNotifyConfigRepository;
  private final ToHrmsNotifyConfigQueryResponseConvert hrmsNotifyConfigQueryResponseConvert;

  public HrmsNotifyConfigService(HrmsNotifyConfigConvert hrmsNotifyConfigConvert, HrmsNotifyConfigRepository hrmsNotifyConfigRepository,
                                 ToHrmsNotifyConfigQueryResponseConvert hrmsNotifyConfigQueryResponseConvert) {
    this.hrmsNotifyConfigConvert = hrmsNotifyConfigConvert;
    this.hrmsNotifyConfigRepository = hrmsNotifyConfigRepository;
    this.hrmsNotifyConfigQueryResponseConvert = hrmsNotifyConfigQueryResponseConvert;
  }

  /**
   * 新增或者修改
   *
   */
  @Transactional(rollbackOn = Exception.class)
  public void save(HrmsNotifyConfigSaveRequest request, String owner) {
    HrmsNotifyConfig hrmsNotifyConfig;
    if (request.getId() == null) {
       hrmsNotifyConfig = hrmsNotifyConfigConvert.fromHrmsNotifyConfigCreateRequest(request);
       hrmsNotifyConfig.setOwner(owner);
    }else {
       hrmsNotifyConfig = hrmsNotifyConfigRepository.findById(request.getId())
           .filter(c -> owner.equals(c.getOwner()))
           .orElse(null);
       if (ObjectUtils.isEmpty(hrmsNotifyConfig)){
           return;
       }
       hrmsNotifyConfigConvert.fromHrmsNotifyConfigCreateRequest(hrmsNotifyConfig,request);
    }

    hrmsNotifyConfigRepository.save(hrmsNotifyConfig);
  }

  /**
   * 查询当前用户的配置
   */
  public HrmsNotifyConfigQueryResponse query(String owner) {
    HrmsNotifyConfigQueryResponse response = new HrmsNotifyConfigQueryResponse();
    HrmsNotifyConfig config = hrmsNotifyConfigRepository.findByOwnerAndEnabledTrue(owner);
    if (config == null) {
      // 允许未启用时也能查到配置用于回显；回退为按 owner 查第一条
      List<HrmsNotifyConfig> all = hrmsNotifyConfigRepository.findAll();
      config = all.stream()
          .filter(c -> owner.equals(c.getOwner()))
          .findFirst()
          .orElse(null);
    }
    if (config != null) {
      response = hrmsNotifyConfigQueryResponseConvert.fromHrmsNotifyConfig(config);
    }
    return response;
  }
}
