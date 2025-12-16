/**
 * 国际化配置
 */
import { createI18n } from 'vue-i18n'

const messages = {
  'zh-CN': {
    menus: {
      login: {
        title: '登录'
      },
      register: {
        title: '注册'
      }
    }
  }
}

const i18n = createI18n({
  legacy: false,
  locale: 'zh-CN',
  fallbackLocale: 'zh-CN',
  messages
})

export const $t = i18n.global.t

export default i18n