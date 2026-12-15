import { defineConfig } from 'vitepress'

const enSidebar = [
  {
    text: 'Getting started',
    items: [
      { text: 'Introduction', link: '/guide/getting-started' },
      { text: 'Core concepts', link: '/guide/core-concepts' },
      { text: 'Layout and modifiers', link: '/guide/layout' },
    ],
  },
  {
    text: 'Building interfaces',
    items: [
      { text: 'Components', link: '/guide/components' },
      { text: 'Theming', link: '/guide/theming' },
      { text: 'Text, images, and icons', link: '/guide/text-graphics' },
      { text: 'Animation', link: '/guide/animation' },
      { text: 'Input and back handling', link: '/guide/input-back' },
    ],
  },
  {
    text: 'Utilities',
    items: [
      { text: 'Overview', link: '/guide/utilities' },
      { text: 'Navigation', link: '/guide/utilities-navigation' },
      { text: 'Koin', link: '/guide/utilities-koin' },
      { text: 'Coil', link: '/guide/utilities-coil' },
      { text: 'Paging', link: '/guide/utilities-paging' },
    ],
  },
  {
    text: 'Platforms',
    items: [
      { text: 'Windows and platforms', link: '/guide/platforms' },
      { text: 'FAQ', link: '/guide/faq' },
    ],
  },
]

const zhSidebar = [
  {
    text: '入门',
    items: [
      { text: '简介', link: '/zh/guide/getting-started' },
      { text: '核心概念', link: '/zh/guide/core-concepts' },
      { text: '布局与修饰符', link: '/zh/guide/layout' },
    ],
  },
  {
    text: '构建界面',
    items: [
      { text: '组件', link: '/zh/guide/components' },
      { text: '主题', link: '/zh/guide/theming' },
      { text: '文本、图片与图标', link: '/zh/guide/text-graphics' },
      { text: '动画', link: '/zh/guide/animation' },
      { text: '输入与返回键', link: '/zh/guide/input-back' },
    ],
  },
  {
    text: '实用库',
    items: [
      { text: '概览', link: '/zh/guide/utilities' },
      { text: 'Navigation', link: '/zh/guide/utilities-navigation' },
      { text: 'Koin', link: '/zh/guide/utilities-koin' },
      { text: 'Coil', link: '/zh/guide/utilities-coil' },
      { text: 'Paging', link: '/zh/guide/utilities-paging' },
    ],
  },
  {
    text: '平台',
    items: [
      { text: '窗口与平台', link: '/zh/guide/platforms' },
      { text: '常见问题', link: '/zh/guide/faq' },
    ],
  },
]

export default defineConfig({
  title: 'Compencil',
  description: 'A GPU-first, Compose-style UI framework for Kotlin Multiplatform.',
  cleanUrls: true,
  lastUpdated: true,
  head: [
    ['meta', { name: 'theme-color', content: '#6650a4' }],
    ['link', { rel: 'icon', type: 'image/svg+xml', href: '/compencil.svg' }],
  ],
  themeConfig: {
    logo: '/compencil.svg',
    socialLinks: [
      { icon: 'github', link: 'https://github.com/Enaium/compencil' },
    ],
    search: { provider: 'local' },
    footer: {
      message: 'Released under the MIT License.',
      copyright: 'Copyright © 2026 Enaium',
    },
    nav: [
      { text: 'Guide', link: '/guide/getting-started' },
      { text: 'Utilities', link: '/guide/utilities' },
      { text: 'GitHub', link: 'https://github.com/Enaium/compencil' },
    ],
    sidebar: enSidebar,
    outline: { level: [2, 3], label: 'On this page' },
    docFooter: { prev: 'Previous', next: 'Next' },
    langMenuLabel: 'Change language',
    returnToTopLabel: 'Back to top',
  },
  locales: {
    root: {
      label: 'English',
      lang: 'en-US',
    },
    zh: {
      label: '简体中文',
      lang: 'zh-CN',
      link: '/zh/',
      themeConfig: {
        logo: '/compencil.svg',
        nav: [
          { text: '指南', link: '/zh/guide/getting-started' },
          { text: '实用库', link: '/zh/guide/utilities' },
          { text: 'GitHub', link: 'https://github.com/Enaium/compencil' },
        ],
        sidebar: zhSidebar,
        outline: { level: [2, 3], label: '本页目录' },
        docFooter: { prev: '上一页', next: '下一页' },
        langMenuLabel: '切换语言',
        returnToTopLabel: '回到顶部',
        footer: {
          message: '基于 MIT 许可证发布。',
          copyright: '版权所有 © 2026 Enaium',
        },
      },
    },
  },
})
