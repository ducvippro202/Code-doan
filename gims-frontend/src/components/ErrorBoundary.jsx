import React from 'react';

export default class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, errorMessage: '' };
  }

  static getDerivedStateFromError(error) {
    return {
      hasError: true,
      errorMessage: error?.message || 'Lỗi không xác định khi hiển thị trang.',
    };
  }

  componentDidCatch(error, errorInfo) {
    if (import.meta.env.DEV) {
      console.error('[GIMS ErrorBoundary]', error, errorInfo);
    }
  }

  handleReload = () => {
    window.location.reload();
  };

  handleGoHome = () => {
    this.setState({ hasError: false, errorMessage: '' });
    window.location.assign('/');
  };

  render() {
    if (this.state.hasError) {
      return (
        <div className="error-boundary-screen" role="alert" aria-live="assertive">
          <div className="error-boundary-card">
            <div className="error-boundary-badge">Sự cố hiển thị giao diện</div>
            <h1 className="error-boundary-title">Đã xảy ra lỗi ngoài ý muốn</h1>
            <p className="error-boundary-desc">
              Ứng dụng gặp sự cố tạm thời khi hiển thị trang này. Dữ liệu đã lưu trong cơ sở dữ liệu
              của bạn không bị ảnh hưởng. Vui lòng tải lại trang hoặc quay về trang chủ.
            </p>
            {this.state.errorMessage && (
              <div className="error-boundary-detail">
                <strong>Chi tiết kỹ thuật:</strong> {this.state.errorMessage}
              </div>
            )}
            <div className="error-boundary-actions">
              <button type="button" className="btn btn-primary" onClick={this.handleReload}>
                Tải lại trang
              </button>
              <button type="button" className="btn btn-secondary" onClick={this.handleGoHome}>
                Quay về trang chủ
              </button>
            </div>
          </div>
        </div>
      );
    }

    return this.props.children;
  }
}
