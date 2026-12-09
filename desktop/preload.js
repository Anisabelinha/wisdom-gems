// The only bridge between the Wisdom Gems page and the computer.
const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('wgDesktop', {
  popup: (info) => ipcRenderer.send('wg:popup', info),          // show the floating card
  openMain: () => ipcRenderer.send('wg:open-main'),
  getLogin: () => ipcRenderer.invoke('wg:get-login'),
  setLogin: (on) => ipcRenderer.send('wg:set-login', !!on),
  savePdf: (name) => ipcRenderer.invoke('wg:save-pdf', name)
});
