import React, { useState } from 'react';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import Modal from './Modal';

function ModalHarness() {
  const [open, setOpen] = useState(false);
  return (
    <div>
      <button type="button" onClick={() => setOpen(true)}>
        Mở hộp thoại
      </button>
      <Modal
        isOpen={open}
        onClose={() => setOpen(false)}
        title="Hộp thoại kiểm thử"
        footer={
          <button type="button" onClick={() => setOpen(false)}>
            Xác nhận
          </button>
        }
      >
        <input aria-label="Ô nhập mẫu" />
      </Modal>
    </div>
  );
}

describe('Modal accessibility (focus-trap, scroll-lock, focus restore)', () => {
  it('locks body scroll, traps Tab focus inside modal, closes on Escape, and restores focus', async () => {
    const user = userEvent.setup();
    render(<ModalHarness />);

    const triggerBtn = screen.getByRole('button', { name: 'Mở hộp thoại' });
    await user.click(triggerBtn);

    expect(document.body.style.overflow).toBe('hidden');
    expect(screen.getByRole('dialog', { name: 'Hộp thoại kiểm thử' })).toBeInTheDocument();

    const closeBtn = screen.getByRole('button', { name: 'Đóng hộp thoại' });
    const input = screen.getByLabelText('Ô nhập mẫu');
    const confirmBtn = screen.getByRole('button', { name: 'Xác nhận' });

    // Initial focus enters modal
    expect(closeBtn).toHaveFocus();

    // Tab cycles through focusable elements and wraps around inside modal
    await user.tab();
    expect(input).toHaveFocus();
    await user.tab();
    expect(confirmBtn).toHaveFocus();
    await user.tab();
    expect(closeBtn).toHaveFocus();

    // Shift+Tab wraps backward to last focusable element
    await user.tab({ shift: true });
    expect(confirmBtn).toHaveFocus();

    // Escape closes modal, unlocks scroll, and restores focus to trigger button
    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(document.body.style.overflow).toBe('');
    expect(triggerBtn).toHaveFocus();
  });
});
