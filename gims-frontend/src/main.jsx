import React from 'react';
import ReactDOM from 'react-dom/client';

// Import 5 file CSS tách biệt theo đúng thứ tự tầng thiết kế
import './styles/tokens.css';
import './styles/global.css';
import './styles/layout.css';
import './styles/components.css';
import './styles/pages.css';

import App from './App';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
