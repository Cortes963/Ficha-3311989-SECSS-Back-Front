const action = (label, path, icon = 'bi-arrow-right') => ({ label, path, icon });

export const roleCardsData = {
  ADMINISTRADOR: {
    title: 'Administrador',
    headerClass: 'bg-admin',
    borderClass: 'border-admin',
    icon: 'bi-gear-fill',
    actions: [
      action('Usuarios y rol', '/usuarios', 'bi-people'),
      action('Centros', '/centros', 'bi-building'),
      action('Aprendices', '/aprendices', 'bi-mortarboard'),
      action('Jefes de seguridad', '/jefes-seguridad', 'bi-shield'),
      action('Invitados', '/invitados', 'bi-person-lines-fill'),
      action('Cupos', '/cupos', 'bi-car-front'),
      action('PQRS', '/pqrs', 'bi-chat-left-text')
    ]
  },
  JEFE_SEGURIDAD: {
    title: 'Jefe de seguridad',
    headerClass: 'bg-seguridad',
    borderClass: 'border-seguridad',
    icon: 'bi-shield-shaded',
    actions: [
      action('Usuarios y rol', '/usuarios', 'bi-people'),
      action('Aprendices', '/aprendices', 'bi-mortarboard'),
      action('Celadores', '/celadores', 'bi-person-badge'),
      action('Invitados', '/invitados', 'bi-person-lines-fill'),
      action('Entradas y salidas', '/entradas-salidas', 'bi-journal-text'),
      action('Cupos', '/cupos', 'bi-car-front'),
      action('Reportes', '/reportes', 'bi-file-earmark-text'),
      action('PQRS', '/pqrs', 'bi-chat-left-text')
    ]
  },
  CELADOR: {
    title: 'Celador',
    headerClass: 'bg-seguridad',
    borderClass: 'border-seguridad',
    icon: 'bi-person-badge',
    actions: [
      action('Invitados', '/invitados', 'bi-person-lines-fill'),
      action('Entradas y salidas', '/entradas-salidas', 'bi-journal-text'),
      action('Cupos', '/cupos', 'bi-car-front'),
      action('Reportes', '/reportes', 'bi-file-earmark-text'),
      action('PQRS', '/pqrs', 'bi-chat-left-text')
    ]
  },
  APRENDIZ: {
    title: 'Aprendiz',
    headerClass: 'bg-aprendiz',
    borderClass: 'border-aprendiz',
    icon: 'bi-mortarboard',
    actions: [
      action('Información personal y cuenta', '/perfil', 'bi-person'),
      action('Entradas y salidas', '/entradas-salidas', 'bi-journal-text'),
      action('Vehículos', '/vehiculos', 'bi-bicycle'),
      action('PQRS', '/pqrs', 'bi-chat-left-text')
    ]
  },
  INVITADO: {
    title: 'Invitado',
    headerClass: 'bg-aprendiz',
    borderClass: 'border-aprendiz',
    icon: 'bi-person-lines-fill',
    actions: [
      action('Información personal y cuenta', '/perfil', 'bi-person'),
      action('Entradas y salidas', '/entradas-salidas', 'bi-journal-text'),
      action('Vehículos', '/vehiculos', 'bi-bicycle'),
      action('PQRS', '/pqrs', 'bi-chat-left-text')
    ]
  }
};
