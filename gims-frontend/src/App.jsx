import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import ToastContainer from './components/Toast';
import { AppStateProvider } from './context/AppStateContext';
import AppRouter from './routes/AppRouter';

export default function App() {
  return (
    <AppStateProvider>
      <BrowserRouter>
        <AppRouter />
        <ToastContainer />
      </BrowserRouter>
    </AppStateProvider>
  );
}
