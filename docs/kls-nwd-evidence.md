# Diagnóstico NWD — evidência estática

Referências textuais encontradas nos DEX dos APKs fornecidos, sem executar os APKs:

- CanAllInOne.apk: com.nwd.ACTION_CAN_DOOR_WINDOW, com.nwd.action.steerwheel_angle, com.nwd.can.ACTION_RADAR_SOUND, com.nwd.can.action_show_radar.
- MyCar.apk: mesmas referências e com.nwd.can.service.CanService.
- A20CarkitBackcarService_VP1.9.3.apk: com.nwd.action_hide_radar, com.nwd.action.steerwheel_angle, com.nwd.can.ACTION_RADAR_SOUND, com.nwd.can.action_show_radar.
- com.nwd.carkithd2cam_VP1.1.19.apk: com.nwd.action.360.backcar, com.nwd.ACTION_CAN_DOOR_WINDOW.
- CarkitTMPSService_VP1.0.0.apk: com.nwd.action.tmps.alarm, com.nwd.action.tmps.device, com.nwd.action.tmps.state, com.nwd.action.tmps.query.state.

A ação query.state não será enviada. Strings não demonstram direção da comunicação, permissões, unidades ou contrato Binder. O monitor apenas recebe broadcasts, sem autenticação. Não utilizar para segurança ou manobras. A conexão direta aos serviços requer confirmação de interfaces e permissões.
